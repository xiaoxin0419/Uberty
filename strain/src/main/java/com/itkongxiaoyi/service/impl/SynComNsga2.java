package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.SynComResult;
import com.itkongxiaoyi.entity.SynComResult.*;
import java.math.BigDecimal;
import java.util.*;

/**
 * 第二阶段：以第一阶段 Top20 为上限，用固定五株二进制编码进行 NSGA-II 群落优化。
 * 子流程：PGPR资格检查 → Min-max归一化/菌对距离 → 穷举或遗传搜索 → 输出群落。
 * 三个目标均最大化：F1=min(Ci)，F2=十对平均Bray-Curtis，F3=十对平均广义Jaccard距离。
 * 输出第一帕累托层用于阶段2展示，另将全部最终存活群落交给阶段3；不记录逐代曲线。
 */
final class SynComNsga2 {
    static final String[] KEYS = {"iaa", "phosphateSolubilization", "nitrogenFixation", "eps", "acc"};
    static final int SIZE = 5, POPULATION = 80, GENERATIONS = 500;
    static final double CROSSOVER = .85, MUTATION = .05;
    private final List<RankedStrain> candidates;
    private final Random random;
    private final double[][] normalized;
    private final double[][] bc, jac;
    private final Map<Integer, Individual> cache = new HashMap<>();

    /** 一个群落：mask 中恰好五个1；rank 从0开始，crowding 仅用于保留目标空间多样性。 */
    static final class Individual {
        final int mask;
        final double[] objectives;
        int rank;
        double crowding;
        Individual(int mask, double... objectives) { this.mask = mask; this.objectives = objectives; }
    }

    /** 2.2 在有效候选池内逐功能归一化；常量列跳过，并预计算对称菌对距离以供组合复用。 */
    private SynComNsga2(List<RankedStrain> candidates, long seed, SynComResult result) {
        this.candidates = candidates;
        random = new Random(seed);
        int n = candidates.size();
        normalized = new double[n][KEYS.length];
        List<String> inactive = new ArrayList<>();
        for (int k = 0; k < KEYS.length; k++) {
            double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
            for (RankedStrain s : candidates) {
                double v = s.getPgprRaw().get(KEYS[k]).doubleValue();
                min = Math.min(min, v); max = Math.max(max, v);
            }
            if (max == min) { inactive.add(KEYS[k]); continue; }
            for (int i = 0; i < n; i++)
                normalized[i][k] = (candidates.get(i).getPgprRaw().get(KEYS[k]).doubleValue() - min) / (max - min);
        }
        result.setInactivePgprMetrics(inactive);
        bc = new double[n][n]; jac = new double[n][n];
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            double[] distances = distances(normalized[i], normalized[j]);
            bc[i][j] = bc[j][i] = distances[0];
            jac[i][j] = jac[j][i] = distances[1];
        }
    }

    /** 阶段2入口；结果写入共享DTO，随机数实例属于本次请求，相同种子可复现。 */
    static void optimize(List<RankedStrain> top, long seed, SynComResult result) {
        result.setRandomSeed(seed);
        result.setMaxGenerations(GENERATIONS);
        result.setCrossoverRate(CROSSOVER);
        result.setMutationRate(MUTATION);
        result.setParetoSolutions(new ArrayList<>());
        result.setFinalistSolutions(new ArrayList<>());
        result.setInactivePgprMetrics(new ArrayList<>());
        // 2.1 五项原始 PGPR 必须完整、非负、有限；不补零、不从 Top20 外补位。
        List<RankedStrain> eligible = new ArrayList<>();
        List<Integer> excluded = new ArrayList<>();
        for (RankedStrain strain : top) {
            boolean complete = strain.getPgprRaw() != null;
            for (String key : KEYS) {
                BigDecimal v = complete ? strain.getPgprRaw().get(key) : null;
                if (v == null || v.signum() < 0 || !Double.isFinite(v.doubleValue())) complete = false;
            }
            if (complete) eligible.add(strain); else excluded.add(strain.getId());
        }
        result.setExcludedPgprIds(excluded);
        result.setOptimizationCandidateSize(eligible.size());
        result.setOptimizationCandidateIds(eligible.stream().map(RankedStrain::getId).toList());
        long count = combinations(eligible.size());
        result.setPossibleCombinations(count);
        // 2.3 可行性分支：不足5株返回；C(n,5)<=80全穷举，否则运行80个体、500代搜索。
        if (eligible.size() < SIZE) {
            result.setOptimizationStatus("INSUFFICIENT_DATA");
            result.setOptimizationMessage("Fewer than five Top20 strains have complete nonnegative PGPR measurements. No replacements or missing-value imputation were used.");
            return;
        }
        SynComNsga2 engine = new SynComNsga2(eligible, seed, result);
        int p = (int) Math.min(POPULATION, count);
        result.setPopulationSize(p);
        List<Individual> population;
        if (count <= POPULATION) {
            population = new ArrayList<>();
            for (int mask : masks(eligible.size())) population.add(engine.evaluate(mask));
            result.setOptimizationStatus("EXACT_SMALL_POOL");
            result.setOptimizationMessage("All feasible combinations were evaluated; the returned front is exact for the eligible pool.");
            rank(population);
        } else {
            List<Integer> initial = masks(eligible.size());
            Collections.shuffle(initial, engine.random);
            population = new ArrayList<>();
            for (int i = 0; i < p; i++) population.add(engine.evaluate(initial.get(i)));
            rank(population);
            // 2.4 每代：锦标赛选父代 → 两点交叉/五株修复 → 交换变异 → 去重 → 精英生存。
            for (int generation = 1; generation <= GENERATIONS; generation++) {
                LinkedHashMap<Integer, Individual> offspring = new LinkedHashMap<>();
                // Bounded retries: never spin forever when diversity collapses.
                for (int attempts = 0; offspring.size() < p && attempts < p * 30; attempts++) {
                    int a = engine.tournament(population).mask, b = engine.tournament(population).mask;
                    int[] children = engine.cross(a, b);
                    for (int child : children) {
                        if (engine.random.nextDouble() < MUTATION) child = engine.swap(child);
                        offspring.putIfAbsent(child, engine.evaluate(child));
                        if (offspring.size() == p) break;
                    }
                }
                if (offspring.size() < p) {
                    Collections.shuffle(initial, engine.random);
                    for (int mask : initial) {
                        offspring.putIfAbsent(mask, engine.evaluate(mask));
                        if (offspring.size() == p) break;
                    }
                }
                LinkedHashMap<Integer, Individual> merged = new LinkedHashMap<>();
                for (Individual item : population) merged.put(item.mask, item);
                merged.putAll(offspring);
                population = survive(new ArrayList<>(merged.values()), p);
            }
            result.setGenerations(GENERATIONS);
            result.setOptimizationStatus("NSGA2_COMPLETE");
            result.setOptimizationMessage("500 generations completed. This is the final population's approximate Pareto front, not a guarantee of global optimality.");
        }
        // 2.5 输出：前沿默认按 F1→F2→F3 展示；第三阶段拿全部存活群落，而非仅第一层。
        List<Individual> front = rank(population).get(0);
        front.sort(Comparator.<Individual>comparingDouble(v -> v.objectives[0]).reversed()
                .thenComparing(Comparator.<Individual>comparingDouble(v -> v.objectives[1]).reversed())
                .thenComparing(Comparator.<Individual>comparingDouble(v -> v.objectives[2]).reversed())
                .thenComparingInt(v -> v.mask));
        result.setParetoSolutions(front.stream().map(engine::solution).toList());
        result.setFinalistSolutions(population.stream().sorted(Comparator.comparingInt(v -> v.mask))
                .map(engine::solution).toList());
        result.setCombinationsEvaluated(engine.cache.size());
        // Compatibility: existing clients can still read the default community's members.
        SynCom selected = new SynCom();
        selected.setMembers(result.getParetoSolutions().get(0).getMembers());
        selected.setPairwise(result.getParetoSolutions().get(0).getPairwise());
        result.setSyncom(selected);
    }

    /** C(n,5)：统计不同五株组合数量，避免强行凑满80个重复群落。 */
    static long combinations(int n) {
        if (n < SIZE) return 0;
        long value = 1;
        for (int i = 1; i <= SIZE; i++) value = value * (n - SIZE + i) / i;
        return value;
    }

    /** 枚举所有合法五株编码（最多 C(20,5)=15504），也用于搜索去重后的补充抽样。 */
    static List<Integer> masks(int n) {
        List<Integer> result = new ArrayList<>();
        for (int a = 0; a < n; a++) for (int b = a + 1; b < n; b++)
            for (int c = b + 1; c < n; c++) for (int d = c + 1; d < n; d++)
                for (int e = d + 1; e < n; e++) result.add((1 << a) | (1 << b) | (1 << c) | (1 << d) | (1 << e));
        return result;
    }

    /** BC=Σ|a-b|/Σ(a+b)；广义Jaccard距离=1-Σmin/Σmax。双零向量距离约定为0。 */
    static double[] distances(double[] a, double[] b) {
        double difference = 0, sum = 0, min = 0, max = 0;
        for (int k = 0; k < a.length; k++) {
            difference += Math.abs(a[k] - b[k]); sum += a[k] + b[k];
            min += Math.min(a[k], b[k]); max += Math.max(a[k], b[k]);
        }
        return new double[]{sum == 0 ? 0 : difference / sum, max == 0 ? 0 : 1 - min / max};
    }

    /** 按组合编码缓存 F1/F2/F3；五株恰好十对，距离只表示功能差异，不代表代谢合作。 */
    private Individual evaluate(int mask) {
        return cache.computeIfAbsent(mask, key -> {
            double f1 = 1, f2 = 0, f3 = 0;
            for (int i = 0; i < candidates.size(); i++) if ((mask & (1 << i)) != 0) {
                f1 = Math.min(f1, candidates.get(i).getCloseness());
                for (int j = i + 1; j < candidates.size(); j++) if ((mask & (1 << j)) != 0) {
                    f2 += bc[i][j]; f3 += jac[i][j];
                }
            }
            return new Individual(mask, f1, f2 / 10, f3 / 10);
        });
    }

    /** 最大化支配：a所有目标不差于b，且至少一个严格更好。 */
    static boolean dominates(Individual a, Individual b) {
        boolean better = false;
        for (int k = 0; k < 3; k++) {
            if (a.objectives[k] < b.objectives[k]) return false;
            better |= a.objectives[k] > b.objectives[k];
        }
        return better;
    }

    /** 非支配分层并计算各层拥挤距离；第三阶段也复用它，在共同样本内重算GA层级。 */
    static List<List<Individual>> rank(List<Individual> population) {
        int n = population.size();
        List<List<Integer>> dominated = new ArrayList<>();
        int[] counts = new int[n];
        for (int i = 0; i < n; i++) dominated.add(new ArrayList<>());
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            if (dominates(population.get(i), population.get(j))) { dominated.get(i).add(j); counts[j]++; }
            else if (dominates(population.get(j), population.get(i))) { dominated.get(j).add(i); counts[i]++; }
        }
        List<Integer> current = new ArrayList<>();
        for (int i = 0; i < n; i++) if (counts[i] == 0) current.add(i);
        List<List<Individual>> fronts = new ArrayList<>();
        while (!current.isEmpty()) {
            List<Integer> next = new ArrayList<>();
            List<Individual> front = new ArrayList<>();
            for (int index : current) {
                Individual item = population.get(index); item.rank = fronts.size(); front.add(item);
                for (int other : dominated.get(index)) if (--counts[other] == 0) next.add(other);
            }
            crowding(front); fronts.add(front); current = next;
        }
        return fronts;
    }

    /** 同层目标空间稀疏度；极差为0的轴完全跳过，不除零，也不赋予伪边界优势。 */
    static void crowding(List<Individual> front) {
        for (Individual item : front) item.crowding = 0;
        for (int k = 0; k < 3; k++) {
            final int axis = k;
            List<Individual> sorted = new ArrayList<>(front);
            sorted.sort(Comparator.comparingDouble((Individual v) -> v.objectives[axis]).thenComparingInt(v -> v.mask));
            if (sorted.isEmpty()) continue;
            double range = sorted.get(sorted.size() - 1).objectives[k] - sorted.get(0).objectives[k];
            // Skip a constant axis BEFORE assigning boundary infinity: no spurious preference.
            if (range == 0) continue;
            sorted.get(0).crowding = sorted.get(sorted.size() - 1).crowding = Double.POSITIVE_INFINITY;
            for (int i = 1; i < sorted.size() - 1; i++)
                sorted.get(i).crowding += (sorted.get(i + 1).objectives[k] - sorted.get(i - 1).objectives[k]) / range;
        }
    }

    /** 二元锦标赛：优先较低层级，再优先较大拥挤距离，完全相同随机选。 */
    private Individual tournament(List<Individual> population) {
        Individual a = population.get(random.nextInt(population.size()));
        Individual b = population.get(random.nextInt(population.size()));
        if (a.rank != b.rank) return a.rank < b.rank ? a : b;
        if (a.crowding != b.crowding) return a.crowding > b.crowding ? a : b;
        return random.nextBoolean() ? a : b;
    }

    /** 以0.85概率交换二进制片段；不是SBX，交叉后修复到恰好五株。 */
    private int[] cross(int a, int b) {
        if (random.nextDouble() >= CROSSOVER) return new int[]{a, b};
        int left = random.nextInt(candidates.size() + 1), right;
        do { right = random.nextInt(candidates.size() + 1); } while (left == right);
        int lo = Math.min(left, right), hi = Math.max(left, right);
        int segment = ((1 << hi) - 1) ^ ((1 << lo) - 1);
        return new int[]{repair((a & ~segment) | (b & segment)), repair((b & ~segment) | (a & segment))};
    }

    /** 随机增删选中位，满足群落固定五株约束。 */
    private int repair(int mask) {
        while (Integer.bitCount(mask) > SIZE) mask &= ~(1 << chooseBit(mask, true));
        while (Integer.bitCount(mask) < SIZE) mask |= 1 << chooseBit(mask, false);
        return mask;
    }

    /** 从选中/未选中位置中均匀抽取一位，供修复和变异使用。 */
    private int chooseBit(int mask, boolean selected) {
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) if (((mask & (1 << i)) != 0) == selected) positions.add(i);
        return positions.get(random.nextInt(positions.size()));
    }

    /** 每个子代以0.05概率调用：一株换出、一株换入；不修改菌株基因组。 */
    private int swap(int mask) {
        int remove = chooseBit(mask, true), add = chooseBit(mask, false);
        return (mask & ~(1 << remove)) | (1 << add);
    }

    /** 父子代去重合并后，按非支配层逐层收取；末层按拥挤距离截断。 */
    private static List<Individual> survive(List<Individual> merged, int size) {
        List<Individual> next = new ArrayList<>();
        for (List<Individual> front : rank(merged)) {
            front.sort(Comparator.comparingDouble((Individual v) -> v.crowding).reversed().thenComparingInt(v -> v.mask));
            for (Individual item : front) { if (next.size() == size) break; next.add(item); }
            if (next.size() == size) break;
        }
        rank(next);
        return next;
    }

    /** 编码转DTO：五株成员、原始/归一化PGPR、十对功能距离、雷达图均值及三个目标。 */
    private ParetoSolution solution(Individual item) {
        ParetoSolution result = new ParetoSolution();
        result.setF1(item.objectives[0]); result.setF2(item.objectives[1]); result.setF3(item.objectives[2]);
        List<Member> members = new ArrayList<>(); List<Pair> pairs = new ArrayList<>();
        Map<String, Double> means = new LinkedHashMap<>();
        for (String key : KEYS) means.put(key, 0.0);
        StringBuilder encoding = new StringBuilder();
        for (int i = 0; i < candidates.size(); i++) {
            boolean chosen = (item.mask & (1 << i)) != 0;
            encoding.append(chosen ? '1' : '0');
            if (!chosen) continue;
            RankedStrain s = candidates.get(i); Member member = new Member();
            member.setId(s.getId()); member.setNumber(s.getNumber()); member.setScientificName(s.getScientificName());
            member.setGenus(s.getGenus()); member.setSpecies(s.getSpecies());
            member.setTotalScore(s.getTotalScore()); member.setCloseness(s.getCloseness());
            member.setIsolationSourceLevel1(s.getIsolationSourceLevel1());
            member.setIsolationSourceLevel2(s.getIsolationSourceLevel2()); member.setIsolationSourceLevel3(s.getIsolationSourceLevel3());
            member.setPgprRaw(s.getPgprRaw()); member.setPgprDetail(s.getPgprDetail());
            Map<String, Double> fingerprint = new LinkedHashMap<>();
            for (int k = 0; k < KEYS.length; k++) {
                fingerprint.put(KEYS[k], normalized[i][k]);
                means.put(KEYS[k], means.get(KEYS[k]) + normalized[i][k] / SIZE);
            }
            member.setPgprNormalized(fingerprint); members.add(member);
            for (int j = i + 1; j < candidates.size(); j++) if ((item.mask & (1 << j)) != 0) {
                RankedStrain other = candidates.get(j); Pair pair = new Pair();
                pair.setStrainAId(s.getId()); pair.setStrainANumber(s.getNumber()); pair.setStrainAName(s.getScientificName());
                pair.setStrainBId(other.getId()); pair.setStrainBNumber(other.getNumber()); pair.setStrainBName(other.getScientificName());
                pair.setBrayCurtis(bc[i][j]); pair.setJaccardDistance(jac[i][j]); pairs.add(pair);
            }
        }
        result.setKey(members.stream().map(v -> v.getId().toString()).reduce((a,b) -> a + "-" + b).orElse(""));
        result.setEncoding(encoding.toString()); result.setMembers(members); result.setPairwise(pairs); result.setMeanFunctions(means);
        return result;
    }
}

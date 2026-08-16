package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.CropTolerance;
import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.SoilProperty;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.entity.SynComRequest;
import com.itkongxiaoyi.entity.SynComResult;
import com.itkongxiaoyi.mapper.SynComMetaMapper;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.SynComService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;

/**
 * SynCom 推荐算法实现 —— 遗传算法（GA）版。
 *
 * 数据来源：microbial_strains_pro 表（包含 isolation_source_level_1/2/3、pH/盐度区间、PGPR 五项）。
 *
 * 流程：
 * 1. 模式判定：用户输入盐度 → SOIL_CROP（pH + 盐度参与硬筛选与环境评分，环境权重 40%）
 *             未输入盐度 → ISOLATION_ONLY（仅 pH 参与环境评分，环境权重 30%）
 * 2. 隔离源过滤：按用户选中的隔离源级别（level1/level2/level3 可任选其一或任意组合）过滤菌株进入候选。
 * 3. 环境硬性筛选：有效 pH / 盐度不在菌株生长区间内 → 淘汰。
 * 4. 单株综合评分（环境 + PGPR 五项）取 Top20 作为候选池。
 * 5. 遗传算法寻优（P=80，pC=0.8，pM=0.1，σ=16，最多 100 代）：
 *    - 适应度 = 0.4 × 成员单株综合分均值 + 0.6 × 两两互作评分均值（互作 = 环境40 + 互补40 + 冗余20）
 *    - 随机初始种群 → 精英保留 σ 株 → 交叉/变异生成新种群；
 *    - 三个收敛准则（种群一致 / 稳态 / 连续 10 代无改善）或达到最大代数即停止。
 */
@Service
public class SynComServiceImpl implements SynComService {

    // ---- 区间边缘宽度 ----
    private static final BigDecimal PH_EDGE = new BigDecimal("0.5");
    private static final BigDecimal SALINITY_EDGE = new BigDecimal("0.5");
    /** 两株菌最佳区间重叠比例 ≥ 80% 视为"几乎完全重叠" */
    private static final BigDecimal OVERLAP_FULL_RATIO = new BigDecimal("0.8");

    // ---- 候选与组合 ----
    private static final int CANDIDATE_SIZE = 20;
    private static final int SYNCOM_SIZE = 5;

    // ---- 遗传算法参数 ----
    private static final int POPULATION_SIZE = 80;
    private static final int MAX_GENERATIONS = 100;
    private static final double CROSSOVER_RATE = 0.8;
    private static final double MUTATION_RATE = 0.1;
    private static final int PARENT_COUNT = 16;
    private static final double MEMBER_WEIGHT = 0.4;

    // ---- 收敛准则 ----
    private static final double CONV_DIVERSITY_RATIO = 0.10;
    private static final double CONV_STABILITY_DELTA = 0.01;
    private static final int CONV_NO_IMPROVE_GENS = 10;
    private static final double CONV_IMPROVE_DELTA = 0.01;

    private static final int ADVANTAGE_THRESHOLD = 15;

    private static final String KEY_NF = "nitrogenFixation";
    private static final String KEY_PS = "phosphateSolubilization";
    private static final String KEY_IAA = "iaa";
    private static final String KEY_EPS = "eps";
    private static final String KEY_ACC = "acc";
    private static final String[] PGPR_KEYS = {KEY_NF, KEY_PS, KEY_IAA, KEY_EPS, KEY_ACC};

    private final Random random = new Random();

    @Autowired
    private StrainMapper strainMapper;

    @Autowired
    private SynComMetaMapper synComMetaMapper;

    @Override
    public List<String> provinces() {
        return synComMetaMapper.findDistinctProvinces();
    }

    @Override
    public List<String> citiesByProvince(String province) {
        if (blankToNull(province) == null) {
            return Collections.emptyList();
        }
        return synComMetaMapper.findCitiesByProvince(province.trim());
    }

    @Override
    public List<SoilProperty> soilTypes(String province, String city) {
        if (blankToNull(province) == null || blankToNull(city) == null) {
            return Collections.emptyList();
        }
        return synComMetaMapper.findSoilTypes(province.trim(), city.trim());
    }

    @Override
    public List<CropTolerance> crops() {
        return synComMetaMapper.findCrops();
    }

    @Override
    public Map<String, Object> isolationSources(String level1, String level2, String level3) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("level1", strainMapper.findDistinctLevel1(blankToNull(level2), blankToNull(level3)));
        data.put("level2", strainMapper.findDistinctLevel2(blankToNull(level1), blankToNull(level3)));
        data.put("level3", strainMapper.findDistinctLevel3(blankToNull(level1), blankToNull(level2)));
        return data;
    }

    private static String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
    private BigDecimal resolveRegionPh(SynComRequest request) {
        String province = blankToNull(request.getProvince());
        String city = blankToNull(request.getCity());
        String soilType = blankToNull(request.getSoilType());
        if (province == null || city == null) {
            return null;
        }
        List<SoilProperty> soils = synComMetaMapper.findSoilTypes(province, city);
        for (SoilProperty s : soils) {
            if (soilType != null && !soilType.equals(s.getSoilTypeName())) {
                continue;
            }
            if (s.getPhMin() != null && s.getPhMax() != null) {
                return s.getPhMin().add(s.getPhMax())
                        .divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    @Override
    public SynComResult recommend(SynComRequest request) {
        // ---- 地区维度：根据省份+城市+土壤类型推导默认 pH ----
        BigDecimal regionPh = resolveRegionPh(request);
        boolean userPh = request.getPh() != null;
        boolean userSalinity = request.getSalinity() != null;

        BigDecimal ph = userPh ? request.getPh() : regionPh;
        BigDecimal salinity = userSalinity ? request.getSalinity() : null;

        // ---- 作物兜底：选择了作物但未填盐度 → 用作物耐盐阈值推导盐度，强制进入 SOIL_CROP ----
        if (salinity == null) {
            String cropName = blankToNull(request.getCrop());
            if (cropName != null) {
                CropTolerance cropInfo = synComMetaMapper.findCropByName(cropName);
                if (cropInfo != null
                        && cropInfo.getSalinityThresholdMin() != null
                        && cropInfo.getSalinityThresholdMax() != null) {
                    salinity = cropInfo.getSalinityThresholdMin()
                            .add(cropInfo.getSalinityThresholdMax())
                            .divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
                }
            }
        }
        // ---- 盐度必填：未填盐度且作物无法推导（未选作物或作物无阈值数据）→ 报错 ----
        if (salinity == null) {
            throw new IllegalArgumentException("Soil salinity is required — it drives the SOIL_CROP mode");
        }
        boolean useSalinityScoring = true;

        SynComResult result = new SynComResult();
        result.setMode(useSalinityScoring ? "SOIL_CROP" : "ISOLATION_ONLY");
        result.setIsolationSourceLevel1(request.getIsolationSourceLevel1());
        result.setIsolationSourceLevel2(request.getIsolationSourceLevel2());
        result.setIsolationSourceLevel3(request.getIsolationSourceLevel3());
        result.setEffectivePh(ph);
        result.setEffectiveSalinity(salinity);
        result.setUserPh(userPh);
        result.setUserSalinity(userSalinity);

        // ---- 隔离源精确定位（可选，三级可独立任选其一）→ 加载菌株 ----
        boolean useIsolation = blankToNull(request.getIsolationSourceLevel1()) != null
                || blankToNull(request.getIsolationSourceLevel2()) != null
                || blankToNull(request.getIsolationSourceLevel3()) != null;
        StrainQueryParam q = new StrainQueryParam();
        q.setIsolationSourceLevel1(request.getIsolationSourceLevel1());
        q.setIsolationSourceLevel2(request.getIsolationSourceLevel2());
        q.setIsolationSourceLevel3(request.getIsolationSourceLevel3());
        List<MicrobialStrainPro> isolation = useIsolation
                ? strainMapper.list(q)
                : strainMapper.list(new StrainQueryParam());
        result.setIsolationStrains(isolation == null ? 0 : isolation.size());

        // ---- 环境硬性筛选（无 pH/盐度输入时只隔离源筛选即可） ----
        List<MicrobialStrainPro> pool = new ArrayList<>();
        for (MicrobialStrainPro s : isolation) {
            if (ph != null && !inRange(ph, s.getPhGrowthMin(), s.getPhGrowthMax())) continue;
            if (useSalinityScoring && !inRange(salinity, s.getSaltGrowthMin(), s.getSaltGrowthMax())) continue;
            if (s.getPhOptimumMin() == null || s.getPhOptimumMax() == null) continue;
            if (useSalinityScoring && (s.getSaltOptimumMin() == null || s.getSaltOptimumMax() == null)) continue;
            pool.add(s);
        }
        result.setTotalStrains(isolation == null ? 0 : isolation.size());
        result.setFilteredStrains(pool.size());

        if (pool.isEmpty()) {
            result.setRanking(Collections.emptyList());
            result.setCandidateSize(0);
            result.setPopulationSize(POPULATION_SIZE);
            result.setMaxGenerations(MAX_GENERATIONS);
            result.setCrossoverRate(CROSSOVER_RATE);
            result.setMutationRate(MUTATION_RATE);
            result.setParentCount(PARENT_COUNT);
            result.setGenerations(0);
            result.setCombinationsEvaluated(0L);
            result.setRadar(buildRadar(null));
            return result;
        }

        // ---- 单株环境评分 ----
        Map<Integer, Double> envScores = new HashMap<>();
        for (MicrobialStrainPro s : pool) {
            double phScore = ph == null ? 70.0 : phScore(ph, s, useSalinityScoring);
            if (useSalinityScoring) {
                double salScore = salinityScore(salinity, s);
                envScores.put(s.getId(), phScore + salScore);
            } else {
                envScores.put(s.getId(), phScore);
            }
        }

        // ---- PGPR 五项按百分位分档 ----
        Map<Integer, Map<String, Integer>> pgprDetails = pgprScores(pool);

        // ---- 综合得分 ----
        double envWeight = useSalinityScoring ? 0.4 : 0.3;
        double pgprWeight = 1 - envWeight;
        List<SynComResult.RankedStrain> ranking = new ArrayList<>();
        for (MicrobialStrainPro s : pool) {
            SynComResult.RankedStrain r = new SynComResult.RankedStrain();
            r.setId(s.getId());
            r.setNumber(s.getNumber());
            r.setScientificName(s.getScientificName());
            r.setGenus(s.getGenus());
            r.setSpecies(s.getSpecies());
            r.setPhOptimumMin(s.getPhOptimumMin());
            r.setPhOptimumMax(s.getPhOptimumMax());
            r.setSaltOptimumMin(s.getSaltOptimumMin());
            r.setSaltOptimumMax(s.getSaltOptimumMax());
            r.setIsolationSourceLevel1(s.getIsolationSourceLevel1());
            r.setIsolationSourceLevel2(s.getIsolationSourceLevel2());
            r.setIsolationSourceLevel3(s.getIsolationSourceLevel3());
            double env = envScores.get(s.getId());
            int pgprSum = pgprDetails.get(s.getId()).values().stream().mapToInt(Integer::intValue).sum();
            double total = env * envWeight + pgprSum * pgprWeight;
            r.setEnvScore(round(env));
            r.setPgprScore(new BigDecimal(pgprSum));
            r.setTotalScore(round(total));
            r.setPgprDetail(pgprDetails.get(s.getId()));
            ranking.add(r);
        }
        ranking.sort(Comparator.comparing(SynComResult.RankedStrain::getTotalScore).reversed());
        result.setRanking(ranking);

        int candidateN = Math.min(CANDIDATE_SIZE, ranking.size());
        result.setCandidateSize(candidateN);
        List<SynComResult.RankedStrain> candidates = ranking.subList(0, candidateN);

        SynComResult.SynCom best = runGeneticAlgorithm(candidates, useSalinityScoring, result);
        result.setSyncom(best);

        result.setRadar(buildRadar(best));
        return result;
    }

    // =====================================================================
    // 单株评分
    // =====================================================================

    private double phScore(BigDecimal ph, MicrobialStrainPro s, boolean half) {
        BigDecimal optMin = s.getPhOptimumMin();
        BigDecimal optMax = s.getPhOptimumMax();
        BigDecimal gMin = s.getPhGrowthMin();
        BigDecimal gMax = s.getPhGrowthMax();
        if (optMin == null || optMax == null) {
            optMin = gMin;
            optMax = gMax;
        }
        double best = half ? 50 : 100;
        double nearBest = half ? 40 : 90;
        double normal = half ? 30 : 60;
        double nearEdge = half ? 20 : 30;
        double p = ph.doubleValue();

        if (inRange(p, optMin, optMax)) return best;
        double distToBest = distanceToRange(p, optMin.doubleValue(), optMax.doubleValue());
        if (distToBest <= PH_EDGE.doubleValue()) return nearBest;
        double edgeDist = boundaryDistance(p, gMin.doubleValue(), gMax.doubleValue());
        if (edgeDist <= PH_EDGE.doubleValue()) return nearEdge;
        return normal;
    }

    private double salinityScore(BigDecimal salinity, MicrobialStrainPro s) {
        BigDecimal optMin = s.getSaltOptimumMin();
        BigDecimal optMax = s.getSaltOptimumMax();
        BigDecimal gMin = s.getSaltGrowthMin();
        BigDecimal gMax = s.getSaltGrowthMax();
        if (optMin == null || optMax == null) {
            optMin = gMin;
            optMax = gMax;
        }
        double v = salinity.doubleValue();
        if (inRange(v, optMin, optMax)) return 50;
        double distToBest = distanceToRange(v, optMin.doubleValue(), optMax.doubleValue());
        if (distToBest <= SALINITY_EDGE.doubleValue()) return 40;
        double edgeDist = boundaryDistance(v, gMin.doubleValue(), gMax.doubleValue());
        if (edgeDist <= SALINITY_EDGE.doubleValue()) return 20;
        return 30;
    }

    private Map<Integer, Map<String, Integer>> pgprScores(List<MicrobialStrainPro> pool) {
        Map<Integer, Map<String, Integer>> result = new HashMap<>();
        for (MicrobialStrainPro s : pool) {
            result.put(s.getId(), new HashMap<>());
        }
        Map<String, Function<MicrobialStrainPro, BigDecimal>> getters = getPgpGetters();
        for (String key : PGPR_KEYS) {
            List<BigDecimal> values = new ArrayList<>();
            for (MicrobialStrainPro s : pool) {
                BigDecimal v = getters.get(key).apply(s);
                if (v != null) values.add(v);
            }
            values.sort(Collections.reverseOrder());
            Map<BigDecimal, Integer> valueScore = new HashMap<>();
            int n = values.size();
            for (int i = 0; i < n; i++) {
                BigDecimal v = values.get(i);
                if (!valueScore.containsKey(v)) {
                    double percentile = (double) i / n * 100;
                    valueScore.put(v, percentileToScore(percentile));
                }
            }
            for (MicrobialStrainPro s : pool) {
                BigDecimal v = getters.get(key).apply(s);
                int pts = (v == null) ? 5 : valueScore.getOrDefault(v, 5);
                result.get(s.getId()).put(key, pts);
            }
        }
        return result;
    }

    private Map<String, Function<MicrobialStrainPro, BigDecimal>> getPgpGetters() {
        Map<String, Function<MicrobialStrainPro, BigDecimal>> m = new HashMap<>();
        m.put(KEY_NF, MicrobialStrainPro::getNitrogenFixation);
        m.put(KEY_PS, MicrobialStrainPro::getPhosphateSolubilization);
        m.put(KEY_IAA, MicrobialStrainPro::getIaaProduction);
        m.put(KEY_EPS, MicrobialStrainPro::getEpsProduction);
        m.put(KEY_ACC, MicrobialStrainPro::getAccDeaminase);
        return m;
    }

    private int percentileToScore(double percentile) {
        if (percentile < 25) return 20;
        if (percentile < 50) return 15;
        if (percentile < 75) return 10;
        return 5;
    }

    // =====================================================================
    // 遗传算法
    // =====================================================================

    private SynComResult.SynCom runGeneticAlgorithm(List<SynComResult.RankedStrain> candidates,
                                                    boolean useSalinityScoring,
                                                    SynComResult result) {
        int n = candidates.size();
        result.setPopulationSize(POPULATION_SIZE);
        result.setCrossoverRate(CROSSOVER_RATE);
        result.setMutationRate(MUTATION_RATE);
        result.setParentCount(PARENT_COUNT);
        result.setMaxGenerations(MAX_GENERATIONS);
        result.setGenerations(0);
        result.setConverged(false);
        result.setConvergenceCriteria(new ArrayList<>());

        if (n < SYNCOM_SIZE) {
            result.setCombinationsEvaluated(0);
            return null;
        }

        double[] strainScores = new double[n];
        double[][] pairScores = new double[n][n];
        for (int i = 0; i < n; i++) {
            strainScores[i] = candidates.get(i).getTotalScore().doubleValue();
            for (int j = i + 1; j < n; j++) {
                pairScores[i][j] = pairScore(candidates.get(i), candidates.get(j), useSalinityScoring);
                pairScores[j][i] = pairScores[i][j];
            }
        }

        int[][] population = initPopulation(n);

        List<Double> bestHistory = new ArrayList<>();
        List<Double> avgHistory = new ArrayList<>();

        double historicalBest = -1;
        double prevBest = -1;
        int noImproveGens = 0;
        int[] bestIndividual = null;
        int generation = 0;

        for (generation = 1; generation <= MAX_GENERATIONS; generation++) {
            double[] fitness = new double[POPULATION_SIZE];
            double best = -1, sum = 0;
            int bestIdx = 0;
            for (int i = 0; i < POPULATION_SIZE; i++) {
                fitness[i] = fitness(population[i], strainScores, pairScores);
                sum += fitness[i];
                if (fitness[i] > best) {
                    best = fitness[i];
                    bestIdx = i;
                }
            }
            double avg = sum / POPULATION_SIZE;
            bestHistory.add(roundDouble(best));
            avgHistory.add(roundDouble(avg));

            if (best > historicalBest) {
                historicalBest = best;
                bestIndividual = population[bestIdx].clone();
            }

            if (best - prevBest < CONV_IMPROVE_DELTA) {
                noImproveGens++;
            } else {
                noImproveGens = 0;
            }
            prevBest = best;

            boolean diversity = Math.abs(best - avg) < avg * CONV_DIVERSITY_RATIO;
            boolean stability = Math.abs(best - historicalBest) < CONV_STABILITY_DELTA;
            boolean noImprove = noImproveGens >= CONV_NO_IMPROVE_GENS;
            List<String> satisfied = new ArrayList<>();
            if (diversity) satisfied.add("Population homogeneity: |best − avg| < 10% of avg");
            if (stability) satisfied.add("Stable state: |best − historical best| < 0.01");
            if (noImprove) satisfied.add("No improvement for 10 consecutive generations");

            if (diversity && stability && noImprove) {
                result.setConverged(true);
                result.setConvergenceCriteria(satisfied);
                result.setGenerations(generation);
                break;
            }

            population = nextGeneration(population, fitness, n);
        }

        if (generation == MAX_GENERATIONS + 1) {
            generation = MAX_GENERATIONS;
        }
        result.setGenerations(generation);
        result.setCombinationsEvaluated((long) POPULATION_SIZE * generation);
        result.setBestFitnessHistory(bestHistory);
        result.setAvgFitnessHistory(avgHistory);

        if (bestIndividual == null) return null;
        return buildCombo(candidates, bestIndividual, pairScores, strainScores, useSalinityScoring, result);
    }

    private int[][] initPopulation(int n) {
        int[][] population = new int[POPULATION_SIZE][];
        Set<Integer> selected = new HashSet<>();
        for (int i = 0; i < POPULATION_SIZE; i++) {
            selected.clear();
            int[] combo = new int[SYNCOM_SIZE];
            for (int k = 0; k < SYNCOM_SIZE; k++) {
                int idx;
                do {
                    idx = random.nextInt(n);
                } while (selected.contains(idx));
                selected.add(idx);
                combo[k] = idx;
            }
            population[i] = combo;
        }
        return population;
    }

    private int[][] nextGeneration(int[][] population, double[] fitness, int n) {
        Integer[] order = new Integer[POPULATION_SIZE];
        for (int i = 0; i < POPULATION_SIZE; i++) order[i] = i;
        sortByFitnessDesc(order, fitness);

        int[][] next = new int[POPULATION_SIZE][];
        for (int i = 0; i < PARENT_COUNT; i++) {
            next[i] = population[order[i]].clone();
        }
        for (int i = PARENT_COUNT; i < POPULATION_SIZE; i++) {
            int[] child;
            if (random.nextDouble() < CROSSOVER_RATE) {
                int p1 = order[random.nextInt(PARENT_COUNT)];
                int p2 = order[random.nextInt(PARENT_COUNT)];
                child = crossover(population[p1], population[p2], n);
            } else {
                child = population[order[random.nextInt(PARENT_COUNT)]].clone();
            }
            if (random.nextDouble() < MUTATION_RATE) {
                mutate(child, n);
            }
            next[i] = child;
        }
        return next;
    }

    private int[] crossover(int[] a, int[] b, int n) {
        int cut = random.nextInt(SYNCOM_SIZE - 1) + 1;
        int[] child = new int[SYNCOM_SIZE];
        for (int k = 0; k < SYNCOM_SIZE; k++) {
            child[k] = (k < cut) ? a[k] : b[k];
        }
        repair(child, n);
        return child;
    }

    private void mutate(int[] combo, int n) {
        if (n <= SYNCOM_SIZE) return;
        int pos = random.nextInt(combo.length);
        Set<Integer> used = new HashSet<>();
        for (int g : combo) used.add(g);
        int replacement = randomCandidateNotIn(used, n);
        combo[pos] = replacement;
    }

    private int randomCandidateNotIn(Set<Integer> used, int n) {
        if (used.size() >= n) return used.iterator().next();
        int idx;
        do {
            idx = random.nextInt(n);
        } while (used.contains(idx));
        return idx;
    }

    private void repair(int[] combo, int n) {
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < combo.length; i++) {
            if (seen.contains(combo[i])) {
                combo[i] = randomCandidateNotIn(seen, n);
            }
            seen.add(combo[i]);
        }
    }

    private double fitness(int[] combo, double[] strainScores, double[][] pairScores) {
        double memberSum = 0;
        double pairSum = 0;
        int pairs = 0;
        for (int i = 0; i < combo.length; i++) {
            memberSum += strainScores[combo[i]];
            for (int j = i + 1; j < combo.length; j++) {
                pairSum += pairScores[combo[i]][combo[j]];
                pairs++;
            }
        }
        double memberAvg = memberSum / combo.length;
        double pairAvg = pairs == 0 ? 0 : pairSum / pairs;
        return MEMBER_WEIGHT * memberAvg + (1 - MEMBER_WEIGHT) * pairAvg;
    }

    // =====================================================================
    // SynCom 组合构建
    // =====================================================================

    private SynComResult.SynCom buildCombo(List<SynComResult.RankedStrain> candidates,
                                           int[] idx,
                                           double[][] pairScores,
                                           double[] strainScores,
                                           boolean useSalinityScoring,
                                           SynComResult result) {
        SynComResult.SynCom combo = new SynComResult.SynCom();
        List<SynComResult.Member> members = new ArrayList<>();
        for (int i : idx) {
            SynComResult.RankedStrain r = candidates.get(i);
            SynComResult.Member m = new SynComResult.Member();
            m.setId(r.getId());
            m.setNumber(r.getNumber());
            m.setScientificName(r.getScientificName());
            m.setGenus(r.getGenus());
            m.setSpecies(r.getSpecies());
            m.setTotalScore(r.getTotalScore());
            m.setIsolationSourceLevel1(r.getIsolationSourceLevel1());
            m.setIsolationSourceLevel2(r.getIsolationSourceLevel2());
            m.setIsolationSourceLevel3(r.getIsolationSourceLevel3());
            m.setPgprDetail(r.getPgprDetail());
            members.add(m);
        }
        combo.setMembers(members);

        List<SynComResult.Pair> pairs = new ArrayList<>();
        double pairSum = 0;
        double envSum = 0, compSum = 0, redunSum = 0;
        int count = 0;
        for (int i = 0; i < idx.length; i++) {
            for (int j = i + 1; j < idx.length; j++) {
                SynComResult.RankedStrain a = candidates.get(idx[i]);
                SynComResult.RankedStrain b = candidates.get(idx[j]);
                int total = (int) Math.round(pairScores[idx[i]][idx[j]]);
                pairSum += total;
                count++;

                int[] detail = computePairDetail(a, b, useSalinityScoring);
                envSum += detail[0];
                compSum += detail[1];
                redunSum += detail[2];

                SynComResult.Pair p = new SynComResult.Pair();
                p.setStrainAId(a.getId());
                p.setStrainANumber(a.getNumber());
                p.setStrainAName(a.getScientificName());
                p.setStrainBId(b.getId());
                p.setStrainBNumber(b.getNumber());
                p.setStrainBName(b.getScientificName());
                p.setEnvScore(detail[0]);
                p.setComplementScore(detail[1]);
                p.setRedundancyScore(detail[2]);
                p.setTotal(detail[3]);
                p.setRelation(relationOf(detail[3]));
                pairs.add(p);
            }
        }
        combo.setPairwise(pairs);
        double pairAvg = count == 0 ? 0 : pairSum / count;
        combo.setScore(round(pairAvg));

        double memberAvg = 0;
        for (int i : idx) memberAvg += strainScores[i];
        memberAvg = memberAvg / idx.length;
        double fitness = MEMBER_WEIGHT * memberAvg + (1 - MEMBER_WEIGHT) * pairAvg;
        combo.setFitness(round(fitness));

        SynComResult.FitnessBreakdown breakdown = new SynComResult.FitnessBreakdown();
        breakdown.setMemberScore(round(memberAvg));
        breakdown.setPairScore(round(pairAvg));
        breakdown.setEnvScore(round(count == 0 ? 0 : envSum / count));
        breakdown.setComplementScore(round(count == 0 ? 0 : compSum / count));
        breakdown.setRedundancyScore(round(count == 0 ? 0 : redunSum / count));
        breakdown.setTotal(round(fitness));
        result.setFitnessBreakdown(breakdown);

        return combo;
    }

    private int[] computePairDetail(SynComResult.RankedStrain a, SynComResult.RankedStrain b, boolean useSalinityScoring) {
        int env;
        if (useSalinityScoring) {
            env = overlapScore(a.getPhOptimumMin(), a.getPhOptimumMax(), b.getPhOptimumMin(), b.getPhOptimumMax(), 20, 10, 0)
                + overlapScore(a.getSaltOptimumMin(), a.getSaltOptimumMax(), b.getSaltOptimumMin(), b.getSaltOptimumMax(), 20, 10, 0);
        } else {
            env = overlapScore(a.getPhOptimumMin(), a.getPhOptimumMax(), b.getPhOptimumMin(), b.getPhOptimumMax(), 40, 20, 0);
        }
        int comp = complementScore(a.getPgprDetail(), b.getPgprDetail());
        int redun = redundancyScore(a.getPgprDetail(), b.getPgprDetail());
        return new int[]{env, comp, redun, env + comp + redun};
    }

    private double pairScore(SynComResult.RankedStrain a, SynComResult.RankedStrain b, boolean useSalinityScoring) {
        int[] detail = computePairDetail(a, b, useSalinityScoring);
        return detail[3];
    }

    private int overlapScore(BigDecimal aMin, BigDecimal aMax, BigDecimal bMin, BigDecimal bMax,
                             int full, int half, int zero) {
        if (aMin == null || aMax == null || bMin == null || bMax == null) return half;
        BigDecimal overlap = aMax.min(bMax).subtract(aMin.max(bMin));
        if (overlap.signum() < 0) return zero;
        BigDecimal lenA = aMax.subtract(aMin);
        BigDecimal lenB = bMax.subtract(bMin);
        BigDecimal maxLen = lenA.max(lenB);
        if (maxLen.signum() <= 0) return full;
        BigDecimal ratio = overlap.divide(maxLen, 6, RoundingMode.HALF_UP);
        return ratio.compareTo(OVERLAP_FULL_RATIO) >= 0 ? full : half;
    }

    private int complementScore(Map<String, Integer> a, Map<String, Integer> b) {
        int total = 0;
        for (String key : PGPR_KEYS) {
            int x = a.getOrDefault(key, 5);
            int y = b.getOrDefault(key, 5);
            total += complementTable(x, y);
        }
        return total;
    }

    private int complementTable(int x, int y) {
        if (x > y) {
            int t = x;
            x = y;
            y = t;
        }
        switch (x) {
            case 5:
                if (y == 5) return 1;
                if (y == 10) return 4;
                if (y == 15) return 6;
                if (y == 20) return 8;
                break;
            case 10:
                if (y == 10) return 2;
                if (y == 15) return 4;
                if (y == 20) return 6;
                break;
            case 15:
                if (y == 15) return 2;
                if (y == 20) return 4;
                break;
            case 20:
                return 1;
            default:
                break;
        }
        return 0;
    }

    private int redundancyScore(Map<String, Integer> a, Map<String, Integer> b) {
        int dup = 0;
        for (String key : PGPR_KEYS) {
            if (a.getOrDefault(key, 0) >= ADVANTAGE_THRESHOLD && b.getOrDefault(key, 0) >= ADVANTAGE_THRESHOLD) {
                dup++;
            }
        }
        return 20 - 4 * dup;
    }

    private String relationOf(int total) {
        if (total >= 90) return "Synergism";
        if (total >= 75) return "Commensalism";
        if (total >= 60) return "Neutralism";
        if (total >= 40) return "Competition";
        return "Antagonism";
    }

    private Map<String, Integer> buildRadar(SynComResult.SynCom combo) {
        Map<String, Integer> radar = new LinkedHashMap<>();
        for (String key : PGPR_KEYS) radar.put(key, 0);
        if (combo != null && combo.getMembers() != null) {
            for (SynComResult.Member m : combo.getMembers()) {
                if (m.getPgprDetail() == null) continue;
                for (String key : PGPR_KEYS) {
                    radar.put(key, radar.get(key) + m.getPgprDetail().getOrDefault(key, 0));
                }
            }
        }
        return radar;
    }

    private boolean inRange(BigDecimal value, BigDecimal min, BigDecimal max) {
        if (value == null) return false;
        if (min == null || max == null) return false;
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }

    private boolean inRange(double value, BigDecimal min, BigDecimal max) {
        if (min == null || max == null) return false;
        return value >= min.doubleValue() && value <= max.doubleValue();
    }

    private double distanceToRange(double value, double min, double max) {
        if (value < min) return min - value;
        if (value > max) return value - max;
        return 0;
    }

    private double boundaryDistance(double value, double min, double max) {
        return Math.min(value - min, max - value);
    }

    private BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
    }

    private double roundDouble(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private void sortByFitnessDesc(Integer[] order, double[] fitness) {
        Arrays.sort(order, (i, j) -> Double.compare(fitness[j], fitness[i]));
    }
}

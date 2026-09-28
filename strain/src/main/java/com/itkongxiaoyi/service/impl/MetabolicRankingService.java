package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.*;
import com.itkongxiaoyi.entity.MetabolicRankingResult.*;
import com.itkongxiaoyi.entity.SynComResult.Member;
import com.itkongxiaoyi.entity.SynComResult.ParetoSolution;
import com.itkongxiaoyi.mapper.StrainPairMetabolicMapper;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataAccessException;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.BiConsumer;

/**
 * 第三阶段：读取已有代谢评分 → 同样本双排名 → 综合Top20 → 网络/热图数据。
 * 不运行蛋白注释或代谢模型重建；数据来自 strain_pair_metabolic_scores。
 * 菌对外键语义是菌株 number，而非主键id；缺失评分按0参与排名，并单独标记。
 */
@Service
public class MetabolicRankingService {
    private final StrainPairMetabolicMapper mapper;
    public MetabolicRankingService(StrainPairMetabolicMapper mapper) { this.mapper = mapper; }

    /** 阶段3入口：接收全部存活群落，写回代谢结果，并把默认群落更新为综合第一名。 */
    public void attach(SynComResult result) {
        List<ParetoSolution> finalists = result.getFinalistSolutions() == null ? List.of() : result.getFinalistSolutions();
        MetabolicRankingResult output;
        try { output = rank(finalists); }
        // 数据源故障不同于某项评分缺失：不可将查询失败伪装为全零结果。
        catch (DataAccessException ex) {
            output = new MetabolicRankingResult();
            output.setSubmittedCount(finalists.size());
            output.setStatus("DATA_SOURCE_UNAVAILABLE");
            output.setMessage("Metabolic scores could not be read. Check the database connection and strain_pair_metabolic_scores table. Stage-two results are not final metabolic recommendations.");
        }
        result.setMetabolicRanking(output);
        if (!output.getTopCommunities().isEmpty()) {
            SynComResult.SynCom selected = new SynComResult.SynCom();
            selected.setMembers(output.getTopCommunities().get(0).getSolution().getMembers());
            selected.setPairwise(output.getTopCommunities().get(0).getSolution().getPairwise());
            result.setSyncom(selected);
        }
    }

    /** 排名主流程：先确定共同参赛群落，再做全部排名，最后截取展示的20个。 */
    MetabolicRankingResult rank(List<ParetoSolution> finalists) {
        MetabolicRankingResult output = new MetabolicRankingResult();
        output.setSubmittedCount(finalists.size());
        if (finalists.isEmpty()) {
            output.setStatus("NO_CANDIDATES"); output.setMessage("No five-strain communities are available for metabolic ranking.");
            return output;
        }
        // 3.1 收集去重number并核对身份；一次查询所有相关菌对，跨群落复用评分。
        Set<Long> numbers = new TreeSet<>();
        Map<Long, Set<Integer>> identities = new HashMap<>();
        for (ParetoSolution solution : finalists) for (Member member : solution.getMembers()) {
            Long number = number(member.getNumber());
            if (number != null) {
                numbers.add(number);
                identities.computeIfAbsent(number, k -> new HashSet<>()).add(member.getId());
            }
        }
        Map<String, StrainPairMetabolicScore> scores = new HashMap<>();
        if (numbers.size() >= 2) for (StrainPairMetabolicScore row : mapper.findWithinNumbers(new ArrayList<>(numbers))) {
            if (row.getStrainANumber() != null && row.getStrainBNumber() != null
                    && row.getStrainANumber() < row.getStrainBNumber())
                scores.put(key(row.getStrainANumber(), row.getStrainBNumber()), row);
        }
        // 3.2 共同参赛集合：排除非法身份/非空非法分数；允许空值，community中分别补零。
        List<Community> eligibleCommunities = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ParetoSolution solution : finalists) {
            if (!seen.add(solution.getKey())) continue;
            ExcludedCommunity excluded = new ExcludedCommunity(); excluded.setKey(solution.getKey());
            List<Member> members = solution.getMembers();
            if (members.size() != 5) excluded.getReasons().add("Community must contain five distinct strains");
            Set<Long> unique = new HashSet<>();
            for (Member member : members) {
                Long n = number(member.getNumber());
                if (n == null) excluded.getReasons().add("Invalid numeric strain number: " + member.getNumber());
                else if (!unique.add(n) || identities.get(n).size() != 1)
                    excluded.getReasons().add("Ambiguous strain number: " + member.getNumber());
            }
            if (excluded.getReasons().isEmpty()) {
                for (int i = 0; i < 5; i++) for (int j = i + 1; j < 5; j++) {
                    String k = key(number(members.get(i).getNumber()), number(members.get(j).getNumber()));
                    if (!valid(scores.get(k))) excluded.getReasons().add("Invalid MIP/MRO for numbers " + k);
                }
            }
            if (!excluded.getReasons().isEmpty()) output.getExcluded().add(excluded);
            else eligibleCommunities.add(community(solution, scores));
        }
        int n = eligibleCommunities.size();
        output.setRankedCount(n);
        if (n == 0) {
            output.setStatus("MISSING_SCORES");
            output.setMessage("No community has valid strain identities and scores. Null or absent scores are allowed and counted as zero.");
            return output;
        }
        // 3.3 同一样本重算GA排名：帕累托层升序，同层按F1→F2→F3降序；不是重新运行遗传搜索。
        List<SynComNsga2.Individual> individuals = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ParetoSolution s = eligibleCommunities.get(i).getSolution();
            individuals.add(new SynComNsga2.Individual(i, s.getF1(), s.getF2(), s.getF3()));
        }
        SynComNsga2.rank(individuals);
        for (int i = 0; i < n; i++) eligibleCommunities.get(i).setGeneticFront(individuals.get(i).rank + 1);
        Comparator<Community> genetic = Comparator.comparingInt(Community::getGeneticFront)
                .thenComparing(Comparator.comparingDouble((Community c) -> c.getSolution().getF1()).reversed())
                .thenComparing(Comparator.comparingDouble((Community c) -> c.getSolution().getF2()).reversed())
                .thenComparing(Comparator.comparingDouble((Community c) -> c.getSolution().getF3()).reversed());
        assignRanks(eligibleCommunities, genetic, Community::setGeneticRank);
        // 3.4 模型排名：MIP总和降序、MRO总和升序；各自转N+1-r积分，相加后再排代谢名次。
        assignRanks(eligibleCommunities, Comparator.comparingDouble(Community::getMipSum).reversed(), Community::setMipRank);
        assignRanks(eligibleCommunities, Comparator.comparingDouble(Community::getMroSum), Community::setMroRank);
        for (Community c : eligibleCommunities) c.setMetabolicScore(2 * (n + 1) - c.getMipRank() - c.getMroRank());
        assignRanks(eligibleCommunities, Comparator.comparingDouble(Community::getMetabolicScore).reversed(), Community::setMetabolicRank);
        // 3.5 两阶段等权融合：综合分=(N+1-GA名次)+(N+1-代谢名次)，越高越好。
        for (Community c : eligibleCommunities) {
            c.setGeneticRankPoints(n + 1 - c.getGeneticRank());
            c.setMetabolicRankPoints(n + 1 - c.getMetabolicRank());
            c.setCombinedScore(c.getGeneticRankPoints() + c.getMetabolicRankPoints());
        }
        assignRanks(eligibleCommunities, Comparator.comparingDouble(Community::getCombinedScore).reversed(), Community::setFinalRank);
        eligibleCommunities.sort(Comparator.comparingDouble(Community::getCombinedScore).reversed()
                .thenComparingDouble(Community::getMetabolicRank).thenComparing(genetic)
                .thenComparing(c -> c.getSolution().getKey()));
        // 3.6 排完全部N个后才取Top20；同分保留并列名次，列表另做稳定排序。
        output.setTopCommunities(new ArrayList<>(eligibleCommunities.subList(0, Math.min(20, n))));
        output.setMipColorMax(Math.max(1, output.getTopCommunities().stream().flatMap(c -> c.getPairs().stream())
                .mapToDouble(Pair::getMip).max().orElse(1)));
        boolean imputed = eligibleCommunities.stream().anyMatch(c -> c.getMissingPairCount() > 0);
        output.setStatus(imputed ? "COMPLETE_WITH_IMPUTATION" : output.getExcluded().isEmpty() ? "COMPLETE" : "COMPLETE_WITH_EXCLUSIONS");
        output.setMessage("Both rankings use exactly the same " + n + " communities. Best rank earns N points; the two rank points are added. Missing scores count as zero and are marked separately; missing MRO may improve the rank. No new simulations are run.");
        return output;
    }

    /** 统一平均名次：并列占第1、2名时均记1.5；避免用任意排序打破数学上的同分。 */
    private static void assignRanks(List<Community> values, Comparator<Community> comparator,
                                    BiConsumer<Community, Double> setter) {
        List<Community> sorted = new ArrayList<>(values); sorted.sort(comparator);
        for (int start = 0; start < sorted.size();) {
            int end = start + 1;
            while (end < sorted.size() && comparator.compare(sorted.get(start), sorted.get(end)) == 0) end++;
            double averageRank = (start + 1 + end) / 2.0;
            for (int i = start; i < end; i++) setter.accept(sorted.get(i), averageRank);
            start = end;
        }
    }

    /** 数据库number虽为文本，菌对表要求数值键；无法安全转成Long则拒绝关联。 */
    private static Long number(String value) {
        if (value == null || !value.trim().matches("[0-9]+")) return null;
        try { return Long.parseLong(value.trim()); } catch (NumberFormatException ex) { return null; }
    }
    /** 无向菌对规范键，与表内 A<B 约束一致。 */
    private static String key(long a, long b) { return Math.min(a,b) + ":" + Math.max(a,b); }
    /** 空记录/空指标合法（后续补零）；NaN、无穷、负MIP或越界MRO不是缺失，仍拒绝。 */
    private static boolean valid(StrainPairMetabolicScore row) {
        return row == null || ((row.getMipScore() == null || (Double.isFinite(row.getMipScore()) && row.getMipScore() >= 0))
                && (row.getMroScore() == null || (Double.isFinite(row.getMroScore()) && row.getMroScore() >= 0 && row.getMroScore() <= 1)));
    }

    /** 3.7 组装展示数据：属/编号同序，十对评分、对称矩阵、节点强度和网络指标。 */
    private static Community community(ParetoSolution solution, Map<String, StrainPairMetabolicScore> scores) {
        Community c = new Community(); c.setSolution(solution);
        List<Member> sorted = new ArrayList<>(solution.getMembers());
        sorted.sort(Comparator.comparing((Member m) -> m.getGenus() == null ? "" : m.getGenus())
                .thenComparingLong(m -> number(m.getNumber())));
        c.setMipMatrix(new Double[5][5]); c.setMroMatrix(new Double[5][5]);
        for (Member m : sorted) {
            Node node = new Node(); node.setId(m.getId()); node.setNumber(m.getNumber());
            node.setGenus(m.getGenus()); node.setScientificName(m.getScientificName()); c.getNodes().add(node);
        }
        BigDecimal mipSum = BigDecimal.ZERO, mroSum = BigDecimal.ZERO;
        for (int i = 0; i < 5; i++) for (int j = i + 1; j < 5; j++) {
            StrainPairMetabolicScore score = scores.get(key(number(sorted.get(i).getNumber()), number(sorted.get(j).getNumber())));
            Pair pair = new Pair(); pair.setNumberA(sorted.get(i).getNumber()); pair.setNumberB(sorted.get(j).getNumber());
            // 分别标记两项缺失：计算值用0，矩阵缺失保留null；对角线同样null但由位置区分。
            // 前端用白线/浅色0*呈现缺失，真实0仍为有效值；缺失MRO补零可能提高排名。
            pair.setMipMissing(score == null || score.getMipScore() == null);
            pair.setMroMissing(score == null || score.getMroScore() == null);
            pair.setMip(pair.isMipMissing() ? 0 : score.getMipScore());
            pair.setMro(pair.isMroMissing() ? 0 : score.getMroScore()); c.getPairs().add(pair);
            if (pair.isMipMissing() || pair.isMroMissing()) c.setMissingPairCount(c.getMissingPairCount() + 1);
            c.getMipMatrix()[i][j] = c.getMipMatrix()[j][i] = pair.isMipMissing() ? null : pair.getMip();
            c.getMroMatrix()[i][j] = c.getMroMatrix()[j][i] = pair.isMroMissing() ? null : pair.getMro();
            mipSum = mipSum.add(BigDecimal.valueOf(pair.getMip())); mroSum = mroSum.add(BigDecimal.valueOf(pair.getMro()));
            if (pair.getMip() > 0) c.setEdgeCount(c.getEdgeCount() + 1);
            c.getNodes().get(i).setStrength(c.getNodes().get(i).getStrength() + pair.getMip());
            c.getNodes().get(j).setStrength(c.getNodes().get(j).getStrength() + pair.getMip());
        }
        c.setMipSum(mipSum.doubleValue()); c.setMroSum(mroSum.doubleValue());
        // 白色占位线不额外贡献指标：密度=count(MIP>0)/10，平均强度=2ΣMIP/5。
        c.setDensity(c.getEdgeCount() / 10.0); c.setAverageStrength(c.getMipSum() * 2 / 5);
        return c;
    }
}

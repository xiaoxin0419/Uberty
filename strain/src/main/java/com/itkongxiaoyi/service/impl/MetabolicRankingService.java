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

@Service
public class MetabolicRankingService {
    private final StrainPairMetabolicMapper mapper;
    public MetabolicRankingService(StrainPairMetabolicMapper mapper) { this.mapper = mapper; }

    public void attach(SynComResult result) {
        List<ParetoSolution> finalists = result.getFinalistSolutions() == null ? List.of() : result.getFinalistSolutions();
        MetabolicRankingResult output;
        try { output = rank(finalists); }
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

    MetabolicRankingResult rank(List<ParetoSolution> finalists) {
        MetabolicRankingResult output = new MetabolicRankingResult();
        output.setSubmittedCount(finalists.size());
        if (finalists.isEmpty()) {
            output.setStatus("NO_CANDIDATES"); output.setMessage("No five-strain communities are available for metabolic ranking.");
            return output;
        }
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
        List<Community> complete = new ArrayList<>();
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
            else complete.add(community(solution, scores));
        }
        int n = complete.size();
        output.setRankedCount(n);
        if (n == 0) {
            output.setStatus("MISSING_SCORES");
            output.setMessage("No community has valid strain identities and scores. Null or absent scores are allowed and counted as zero.");
            return output;
        }
        // Recompute Pareto layers on the SAME complete cohort used for all metabolic ranks.
        List<SynComNsga2.Individual> individuals = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ParetoSolution s = complete.get(i).getSolution();
            individuals.add(new SynComNsga2.Individual(i, s.getF1(), s.getF2(), s.getF3()));
        }
        SynComNsga2.rank(individuals);
        for (int i = 0; i < n; i++) complete.get(i).setGeneticFront(individuals.get(i).rank + 1);
        Comparator<Community> genetic = Comparator.comparingInt(Community::getGeneticFront)
                .thenComparing(Comparator.comparingDouble((Community c) -> c.getSolution().getF1()).reversed())
                .thenComparing(Comparator.comparingDouble((Community c) -> c.getSolution().getF2()).reversed())
                .thenComparing(Comparator.comparingDouble((Community c) -> c.getSolution().getF3()).reversed());
        assignRanks(complete, genetic, Community::setGeneticRank);
        assignRanks(complete, Comparator.comparingDouble(Community::getMipSum).reversed(), Community::setMipRank);
        assignRanks(complete, Comparator.comparingDouble(Community::getMroSum), Community::setMroRank);
        for (Community c : complete) c.setMetabolicScore(2 * (n + 1) - c.getMipRank() - c.getMroRank());
        assignRanks(complete, Comparator.comparingDouble(Community::getMetabolicScore).reversed(), Community::setMetabolicRank);
        for (Community c : complete) {
            c.setGeneticRankPoints(n + 1 - c.getGeneticRank());
            c.setMetabolicRankPoints(n + 1 - c.getMetabolicRank());
            c.setCombinedScore(c.getGeneticRankPoints() + c.getMetabolicRankPoints());
        }
        assignRanks(complete, Comparator.comparingDouble(Community::getCombinedScore).reversed(), Community::setFinalRank);
        complete.sort(Comparator.comparingDouble(Community::getCombinedScore).reversed()
                .thenComparingDouble(Community::getMetabolicRank).thenComparing(genetic)
                .thenComparing(c -> c.getSolution().getKey()));
        output.setTopCommunities(new ArrayList<>(complete.subList(0, Math.min(20, n))));
        output.setMipColorMax(Math.max(1, output.getTopCommunities().stream().flatMap(c -> c.getPairs().stream())
                .mapToDouble(Pair::getMip).max().orElse(1)));
        boolean imputed = complete.stream().anyMatch(c -> c.getMissingPairCount() > 0);
        output.setStatus(imputed ? "COMPLETE_WITH_IMPUTATION" : output.getExcluded().isEmpty() ? "COMPLETE" : "COMPLETE_WITH_EXCLUSIONS");
        output.setMessage("Both rankings use exactly the same " + n + " communities. Best rank earns N points; the two rank points are added. Missing scores count as zero and are marked separately; missing MRO may improve the rank. No new simulations are run.");
        return output;
    }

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

    private static Long number(String value) {
        if (value == null || !value.trim().matches("[0-9]+")) return null;
        try { return Long.parseLong(value.trim()); } catch (NumberFormatException ex) { return null; }
    }
    private static String key(long a, long b) { return Math.min(a,b) + ":" + Math.max(a,b); }
    private static boolean valid(StrainPairMetabolicScore row) {
        return row == null || ((row.getMipScore() == null || (Double.isFinite(row.getMipScore()) && row.getMipScore() >= 0))
                && (row.getMroScore() == null || (Double.isFinite(row.getMroScore()) && row.getMroScore() >= 0 && row.getMroScore() <= 1)));
    }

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
        c.setDensity(c.getEdgeCount() / 10.0); c.setAverageStrength(c.getMipSum() * 2 / 5);
        return c;
    }
}

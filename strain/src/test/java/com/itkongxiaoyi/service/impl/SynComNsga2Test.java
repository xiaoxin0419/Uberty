package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.SynComResult;
import com.itkongxiaoyi.entity.SynComResult.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SynComNsga2Test {
    private static final double[][] VALUES = {
            {7,7,7,7,7}, {6,5,4,6,10}, {8,6,8,5,6}, {2,3,2,3,0},
            {10,4,3,0,3}, {3,10,0,4,4}, {0,3,10,3,2}, {4,0,4,10,8}};
    private static final double[] CI = {1,.49,.53,.17,.62,.58,.45,.70};

    private RankedStrain strain(int id, double ci, double... values) {
        RankedStrain row = new RankedStrain();
        row.setId(id); row.setNumber(String.valueOf((char) ('A' + id - 1))); row.setCloseness(ci);
        Map<String, BigDecimal> raw = new LinkedHashMap<>();
        for (int i = 0; i < 5; i++) raw.put(SynComNsga2.KEYS[i], BigDecimal.valueOf(values[i]));
        row.setPgprRaw(raw);
        return row;
    }

    private List<RankedStrain> example() {
        List<RankedStrain> rows = new ArrayList<>();
        for (int i = 0; i < 8; i++) rows.add(strain(i + 1, CI[i], VALUES[i]));
        return rows;
    }

    @Test
    void exhaustiveEightStrainExampleReturnsActualFrontAndPairValues() {
        SynComResult result = new SynComResult();
        SynComNsga2.optimize(example(), 42, result);
        assertEquals("EXACT_SMALL_POOL", result.getOptimizationStatus());
        assertEquals(56, result.getCombinationsEvaluated());
        assertEquals(56, result.getPopulationSize());
        assertEquals(0, result.getGenerations());
        assertEquals(List.of("1-3-5-6-8", "2-3-5-6-8", "2-5-6-7-8", "4-5-6-7-8"),
                result.getParetoSolutions().stream().map(ParetoSolution::getKey).toList());
        ParetoSolution p1 = result.getParetoSolutions().get(0);
        assertEquals("10101101", p1.getEncoding());
        assertEquals(.53, p1.getF1());
        assertEquals(.3762269555282772, p1.getF2(), 1e-12);
        assertEquals(.5322347814240853, p1.getF3(), 1e-12);
        assertEquals(10, p1.getPairwise().size());
        Pair ef = p1.getPairwise().stream().filter(p -> p.getStrainAId() == 5 && p.getStrainBId() == 6).findFirst().orElseThrow();
        assertEquals(2.1 / 4.1, ef.getBrayCurtis(), 1e-12);
        assertEquals(1 - 1.0 / 3.1, ef.getJaccardDistance(), 1e-12);
    }

    @Test
    void missingAndNegativeValuesAreExcludedWithoutImputation() {
        List<RankedStrain> rows = new ArrayList<>(example().subList(0, 6));
        rows.get(0).getPgprRaw().put("iaa", null);
        rows.get(1).getPgprRaw().put("eps", BigDecimal.valueOf(-1));
        SynComResult result = new SynComResult();
        SynComNsga2.optimize(rows, 42, result);
        assertEquals(List.of(1,2), result.getExcludedPgprIds());
        assertEquals(4, result.getOptimizationCandidateSize());
        assertEquals("INSUFFICIENT_DATA", result.getOptimizationStatus());
        assertTrue(result.getParetoSolutions().isEmpty());
        assertEquals(0, result.getCombinationsEvaluated());
        assertNull(result.getSyncom());
    }

    @Test
    void constantColumnsAndZeroVectorsProduceFiniteZeroDistances() {
        List<RankedStrain> rows = new ArrayList<>();
        for (int i = 1; i <= 5; i++) rows.add(strain(i, .8, 3, 0, 7, 1, 0));
        SynComResult result = new SynComResult();
        SynComNsga2.optimize(rows, 42, result);
        assertEquals(5, result.getInactivePgprMetrics().size());
        assertEquals(1, result.getPossibleCombinations());
        assertEquals(1, result.getParetoSolutions().size());
        assertEquals(0, result.getParetoSolutions().get(0).getF2());
        assertEquals(0, result.getParetoSolutions().get(0).getF3());
        assertArrayEquals(new double[]{0,0}, SynComNsga2.distances(new double[5], new double[5]));
        assertArrayEquals(new double[]{1,1}, SynComNsga2.distances(new double[5], new double[]{1,0,0,0,0}));
    }

    @Test
    void nonDominatedLayersAndCrowdingMatchSixPlanExample() {
        double[][] values = {{.53,.3762,.5322}, {.49,.3127,.4622}, {.45,.3967,.5508},
                {.17,.4245,.5857}, {.45,.4821,.6432}, {.17,.4375,.5999}};
        List<SynComNsga2.Individual> population = new ArrayList<>();
        for (int i = 0; i < values.length; i++) population.add(new SynComNsga2.Individual(i, values[i]));
        SynComNsga2.rank(population);
        assertArrayEquals(new int[]{0,1,1,2,0,1}, population.stream().mapToInt(v -> v.rank).toArray());
        assertEquals(3, population.get(2).crowding, 1e-12);
        List<SynComNsga2.Individual> tied = List.of(
                new SynComNsga2.Individual(1, .5, 0, 0), new SynComNsga2.Individual(2, .5, 0, 0));
        SynComNsga2.crowding(tied);
        assertTrue(tied.stream().allMatch(v -> v.crowding == 0));
    }

    @Test
    void nineStrainNsgaRunMatchesIndependentExhaustiveFrontAndIsReproducible() {
        List<RankedStrain> rows = example();
        rows.add(strain(9, .6, 5, 8, 4, 7, 5));
        SynComResult first = new SynComResult(), second = new SynComResult();
        SynComNsga2.optimize(rows, 1234, first);
        SynComNsga2.optimize(rows, 1234, second);
        assertEquals("NSGA2_COMPLETE", first.getOptimizationStatus());
        assertEquals(500, first.getGenerations());
        assertEquals(first.getParetoSolutions(), second.getParetoSolutions());
        // Independent enumeration oracle (all columns have min 0 and max 10 here).
        Map<String, double[]> evaluated = new LinkedHashMap<>();
        for (int a=0;a<9;a++) for(int b=a+1;b<9;b++) for(int c=b+1;c<9;c++)
            for(int d=c+1;d<9;d++) for(int e=d+1;e<9;e++) {
                int[] ids={a,b,c,d,e}; double f1=1, f2=0, f3=0;
                for(int i=0;i<5;i++) {
                    f1=Math.min(f1,rows.get(ids[i]).getCloseness());
                    for(int j=i+1;j<5;j++) {
                        double diff=0,sum=0,min=0,max=0;
                        for(String key:SynComNsga2.KEYS) {
                            double x=rows.get(ids[i]).getPgprRaw().get(key).doubleValue();
                            double y=rows.get(ids[j]).getPgprRaw().get(key).doubleValue();
                            diff+=Math.abs(x-y);sum+=x+y;min+=Math.min(x,y);max+=Math.max(x,y);
                        }
                        f2+=diff/sum;f3+=1-min/max;
                    }
                }
                evaluated.put((a+1)+"-"+(b+1)+"-"+(c+1)+"-"+(d+1)+"-"+(e+1),new double[]{f1,f2/10,f3/10});
            }
        Set<String> front = new HashSet<>();
        for(var entry:evaluated.entrySet()) {
            double[] x=entry.getValue();
            boolean dominated=evaluated.values().stream().anyMatch(y -> y[0]>=x[0] && y[1]>=x[1] && y[2]>=x[2]
                    && (y[0]>x[0] || y[1]>x[1] || y[2]>x[2]));
            if(!dominated) front.add(entry.getKey());
        }
        assertEquals(front, new HashSet<>(first.getParetoSolutions().stream().map(ParetoSolution::getKey).toList()));
        for(ParetoSolution plan:first.getParetoSolutions()) {
            assertEquals(5, plan.getMembers().stream().map(Member::getId).distinct().count());
            assertEquals(5, plan.getEncoding().chars().filter(v -> v == '1').count());
        }
        assertTrue(first.getCombinationsEvaluated() <= 126);
    }
}

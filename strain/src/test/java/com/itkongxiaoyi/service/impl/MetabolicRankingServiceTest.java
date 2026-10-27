package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.*;
import com.itkongxiaoyi.entity.SynComResult.*;
import com.itkongxiaoyi.mapper.StrainPairMetabolicMapper;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyList;

class MetabolicRankingServiceTest {
    private final StrainPairMetabolicMapper mapper = mock(StrainPairMetabolicMapper.class);
    private final MetabolicRankingService service = new MetabolicRankingService(mapper);

    private ParetoSolution solution(double f1, int... numbers) {
        ParetoSolution s = new ParetoSolution();
        s.setKey(Arrays.toString(numbers)); s.setF1(f1); s.setF2(.4); s.setF3(.6);
        List<Member> members = new ArrayList<>();
        for (int number : numbers) {
            Member m = new Member(); m.setId(number + 1000); m.setNumber(String.valueOf(number));
            m.setGenus("Genus"); m.setScientificName("Strain " + number); members.add(m);
        }
        s.setMembers(members); return s;
    }
    private StrainPairMetabolicScore pair(long a, long b, Double mip, Double mro) {
        StrainPairMetabolicScore r = new StrainPairMetabolicScore();
        r.setStrainANumber(a); r.setStrainBNumber(b); r.setMipScore(mip); r.setMroScore(mro); return r;
    }
    private List<StrainPairMetabolicScore> pairs(ParetoSolution s, double mip, double mro) {
        List<StrainPairMetabolicScore> rows = new ArrayList<>();
        for (int i=0;i<5;i++) for(int j=i+1;j<5;j++) rows.add(pair(
                Long.parseLong(s.getMembers().get(i).getNumber()), Long.parseLong(s.getMembers().get(j).getNumber()), mip,mro));
        return rows;
    }

    @Test
    void usesNumberNotIdAndReproducesExampleNetworkAndTaxonomyMatrices() {
        ParetoSolution s = solution(.53,1,3,5,6,8);
        String[] genera={"Bacillus","Enterobacter","Azospirillum","Bacillus","Pseudomonas"};
        for(int i=0;i<5;i++) s.getMembers().get(i).setGenus(genera[i]);
        List<StrainPairMetabolicScore> rows=List.of(pair(1,3,0.,.72),pair(1,5,2.,.35),pair(1,6,2.,.38),pair(1,8,1.,.45),
                pair(3,5,1.,.41),pair(3,6,2.,.33),pair(3,8,0.,.30),pair(5,6,3.,.18),pair(5,8,3.,.15),pair(6,8,3.,.22));
        when(mapper.findWithinNumbers(anyList())).thenReturn(rows);
        var result=service.rank(List.of(s)); var c=result.getTopCommunities().get(0);
        verify(mapper).findWithinNumbers(List.of(1L,3L,5L,6L,8L));
        assertEquals(17,c.getMipSum()); assertEquals(3.49,c.getMroSum(),1e-12);
        assertEquals(8,c.getEdgeCount()); assertEquals(.8,c.getDensity()); assertEquals(6.8,c.getAverageStrength());
        assertEquals(List.of("5","1","6","3","8"),c.getNodes().stream().map(MetabolicRankingResult.Node::getNumber).toList());
        assertEquals(List.of(9.,5.,10.,3.,7.),c.getNodes().stream().map(MetabolicRankingResult.Node::getStrength).toList());
        for(int i=0;i<5;i++) {
            assertNull(c.getMipMatrix()[i][i]); assertNull(c.getMroMatrix()[i][i]);
            for(int j=0;j<5;j++) { assertEquals(c.getMipMatrix()[i][j],c.getMipMatrix()[j][i]); assertEquals(c.getMroMatrix()[i][j],c.getMroMatrix()[j][i]); }
        }
        assertEquals(2,c.getCombinedScore());
        assertEquals(3,result.getMipColorMax());
    }

    @Test
    void bothRanksUseSameCompleteCohortAndHigherCombinedPointsWin() {
        ParetoSolution a=solution(.9,1,2,3,4,5), b=solution(.8,6,7,8,9,10), c=solution(.7,11,12,13,14,15);
        ParetoSolution missing=solution(1,16,17,18,19,20);
        List<StrainPairMetabolicScore> rows=new ArrayList<>();
        rows.addAll(pairs(a,1,.8)); rows.addAll(pairs(b,3,.1)); rows.addAll(pairs(c,2,.4));
        rows.addAll(pairs(missing,4,0)); rows.get(rows.size()-1).setMipScore(-1.);
        when(mapper.findWithinNumbers(anyList())).thenReturn(rows);
        var result=service.rank(List.of(a,b,c,missing));
        assertEquals(4,result.getSubmittedCount()); assertEquals(3,result.getRankedCount()); assertEquals(1,result.getExcluded().size());
        assertEquals("COMPLETE_WITH_EXCLUSIONS",result.getStatus());
        assertEquals(List.of(b.getKey(),a.getKey(),c.getKey()),result.getTopCommunities().stream().map(v->v.getSolution().getKey()).toList());
        var best=result.getTopCommunities().get(0);
        assertEquals(2,best.getGeneticRank()); assertEquals(1,best.getMetabolicRank()); assertEquals(5,best.getCombinedScore());
        assertTrue(result.getTopCommunities().stream().allMatch(v->v.getGeneticRankPoints()==4-v.getGeneticRank()
                && v.getMetabolicRankPoints()==4-v.getMetabolicRank()));
    }

    @Test
    void metabolicRankUsesOnlyMipSumRegardlessOfMro() {
        ParetoSolution a=solution(.8,1,2,3,4,5), b=solution(.8,6,7,8,9,10),
                c=solution(.8,11,12,13,14,15), d=solution(.8,16,17,18,19,20);
        List<StrainPairMetabolicScore> rows=new ArrayList<>(pairs(a,5,.9));
        rows.addAll(pairs(b,3,.1)); rows.addAll(pairs(c,3,.8)); rows.addAll(pairs(d,1,0));
        when(mapper.findWithinNumbers(anyList())).thenReturn(rows);
        var result=service.rank(List.of(d,c,b,a));
        var communities=result.getTopCommunities();
        assertEquals(a.getKey(),communities.get(0).getSolution().getKey());
        assertEquals(d.getKey(),communities.get(3).getSolution().getKey());
        assertEquals(List.of(1.,2.5,2.5,4.),communities.stream()
                .map(MetabolicRankingResult.Community::getMetabolicRank).toList());
        for (var community : communities) {
            assertEquals(community.getMipSum(),community.getMetabolicScore());
            assertEquals(community.getMipRank(),community.getMetabolicRank());
        }
        // Missing MRO must not improve a community's metabolic or final ranking.
        rows.forEach(row -> row.setMroScore(null));
        var missing=service.rank(List.of(d,c,b,a)).getTopCommunities();
        assertEquals(communities.stream().map(v->v.getSolution().getKey()).toList(),
                missing.stream().map(v->v.getSolution().getKey()).toList());
        assertEquals(communities.stream().map(MetabolicRankingResult.Community::getCombinedScore).toList(),
                missing.stream().map(MetabolicRankingResult.Community::getCombinedScore).toList());
    }

    @Test
    void equalScoresKeepAverageScoringRanksButReceiveSequentialFinalRanks() {
        ParetoSolution a=solution(.8,1,2,3,4,5),b=solution(.8,6,7,8,9,10);
        List<StrainPairMetabolicScore> rows=new ArrayList<>(pairs(a,0,0)); rows.addAll(pairs(b,0,0));
        when(mapper.findWithinNumbers(anyList())).thenReturn(rows);
        var result=service.rank(List.of(b,a)); assertEquals(2,result.getRankedCount());
        assertEquals(List.of(a.getKey(),b.getKey()),result.getTopCommunities().stream().map(v->v.getSolution().getKey()).toList());
        assertEquals(List.of(1,2),result.getTopCommunities().stream().map(MetabolicRankingResult.Community::getFinalRank).toList());
        for(var c:result.getTopCommunities()) {
            assertEquals(1.5,c.getGeneticRank()); assertEquals(1.5,c.getMetabolicRank());
            assertEquals(3,c.getCombinedScore()); assertEquals(0,c.getEdgeCount());
        }
    }

    @Test
    void invalidNumbersAndNonfiniteScoresNeverBecomeMissingZeroEdges() {
        ParetoSolution a=solution(.8,1,2,3,4,5);
        when(mapper.findWithinNumbers(anyList())).thenReturn(List.of(pair(1,2,Double.NaN,.5)));
        var result=service.rank(List.of(a)); assertEquals("MISSING_SCORES",result.getStatus());
        assertTrue(result.getTopCommunities().isEmpty());
        a.getMembers().get(0).setNumber("not-numeric");
        result=service.rank(List.of(a)); assertTrue(result.getExcluded().get(0).getReasons().get(0).contains("Invalid numeric"));
    }

    @Test
    void absentRowsAndNullMetricsCountAsZeroWithoutLosingKnownValues() {
        ParetoSolution a=solution(.8,1,2,3,4,5), b=solution(.7,6,7,8,9,10);
        when(mapper.findWithinNumbers(anyList())).thenReturn(List.of(pair(1,2,3.,null), pair(1,3,null,.4), pair(1,4,0.,0.)));
        var result=service.rank(List.of(a,b));
        assertEquals(2,result.getRankedCount()); assertTrue(result.getExcluded().isEmpty());
        assertEquals("COMPLETE_WITH_IMPUTATION",result.getStatus());
        var c=result.getTopCommunities().stream().filter(v->v.getSolution().getKey().equals(a.getKey())).findFirst().orElseThrow();
        assertEquals(9,c.getMissingPairCount()); assertEquals(3,c.getMipSum()); assertEquals(.4,c.getMroSum());
        assertEquals(1,c.getEdgeCount()); assertEquals(.1,c.getDensity());
        assertEquals(3.,c.getMipMatrix()[0][1]); assertNull(c.getMroMatrix()[0][1]);
        assertNull(c.getMipMatrix()[0][2]); assertEquals(.4,c.getMroMatrix()[0][2]);
        assertEquals(0.,c.getMipMatrix()[0][3]); assertEquals(0.,c.getMroMatrix()[0][3]);
        assertFalse(c.getPairs().get(0).isMipMissing()); assertTrue(c.getPairs().get(0).isMroMissing());
        var empty=result.getTopCommunities().stream().filter(v->v.getSolution().getKey().equals(b.getKey())).findFirst().orElseThrow();
        assertEquals(10,empty.getMissingPairCount()); assertEquals(0,empty.getMipSum()); assertEquals(0,empty.getMroSum());
        assertTrue(result.getTopCommunities().stream().allMatch(v->v.getGeneticRankPoints()==3-v.getGeneticRank()
                && v.getMetabolicRankPoints()==3-v.getMetabolicRank()));
    }

    @Test
    void ranksBeforeTakingTopTwenty() {
        List<ParetoSolution> solutions=new ArrayList<>(); List<StrainPairMetabolicScore> rows=new ArrayList<>();
        for(int i=0;i<21;i++) {
            ParetoSolution s=solution(1-i*.01,i*5+1,i*5+2,i*5+3,i*5+4,i*5+5);
            solutions.add(s); rows.addAll(pairs(s,1,.2));
        }
        when(mapper.findWithinNumbers(anyList())).thenReturn(rows);
        var result=service.rank(solutions); assertEquals(21,result.getRankedCount()); assertEquals(20,result.getTopCommunities().size());
        assertEquals(java.util.stream.IntStream.rangeClosed(1,20).boxed().toList(),
                result.getTopCommunities().stream().map(MetabolicRankingResult.Community::getFinalRank).toList());
        assertEquals(21,result.getTopCommunities().get(0).getGeneticRankPoints());
        assertEquals(11,result.getTopCommunities().get(0).getMetabolicRankPoints());
    }

    @Test
    void databaseFailureIsExplicitAndDoesNotEraseStageTwo() {
        SynComResult result=new SynComResult(); result.setFinalistSolutions(List.of(solution(.8,1,2,3,4,5)));
        when(mapper.findWithinNumbers(anyList())).thenThrow(new org.springframework.dao.DataAccessResourceFailureException("offline"));
        service.attach(result); assertEquals("DATA_SOURCE_UNAVAILABLE",result.getMetabolicRanking().getStatus());
        assertEquals(0,result.getMetabolicRanking().getRankedCount());
    }
}

package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.entity.SynComRequest;
import com.itkongxiaoyi.entity.SynComResult;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.impl.SynComServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SynComServiceImplTest {
    @Mock
    private StrainMapper strainMapper;
    @Mock
    private com.itkongxiaoyi.service.impl.MetabolicRankingService metabolicRankingService;
    @InjectMocks
    private SynComServiceImpl service;

    @Test
    void recommendsAcrossSourcesWhileStillFilteringByEnvironment() {
        MicrobialStrainPro soil = strain(1, "Soil");
        MicrobialStrainPro water = strain(2, "Water");
        MicrobialStrainPro incompatible = strain(3, "Plant");
        incompatible.setSaltGrowthMax(BigDecimal.ONE);
        when(strainMapper.list(any())).thenReturn(List.of(soil, water, incompatible));
        SynComRequest request = new SynComRequest();
        request.setPh(new BigDecimal("7"));
        request.setSalinity(new BigDecimal("2"));

        SynComResult result = service.recommend(request);

        assertEquals(3, result.getTotalStrains());
        assertEquals(2, result.getFilteredStrains());
        assertEquals(2, result.getRanking().size());
        assertTrue(result.getRanking().stream().anyMatch(s -> "Soil".equals(s.getIsolationSourceLevel1())));
        assertTrue(result.getRanking().stream().anyMatch(s -> "Water".equals(s.getIsolationSourceLevel1())));
        ArgumentCaptor<StrainQueryParam> query = ArgumentCaptor.forClass(StrainQueryParam.class);
        verify(strainMapper).list(query.capture());
        assertNull(query.getValue().getIsolationSourceLevel1());
        assertNull(query.getValue().getIsolationSourceLevel2());
        assertNull(query.getValue().getIsolationSourceLevel3());
        assertEquals(1, query.getValue().getIsmodel());
    }

    @Test
    void excludesUnmodeledAndInvalidStrainsAndDoesNotUsePgprForRanking() {
        MicrobialStrainPro best = strain(1, "Soil");
        MicrobialStrainPro weaker = strain(2, "Soil");
        weaker.setPhOptimumMin(new BigDecimal("5"));
        weaker.setPhOptimumMax(new BigDecimal("5"));
        weaker.setIaaProduction(new BigDecimal("999"));
        MicrobialStrainPro unmodeled = strain(3, "Soil");
        unmodeled.setIsmodel(0);
        MicrobialStrainPro missingFlag = strain(4, "Soil");
        missingFlag.setIsmodel(null);
        MicrobialStrainPro invalid = strain(5, "Soil");
        invalid.setSaltGrowthMax(BigDecimal.ZERO);
        when(strainMapper.list(any())).thenReturn(List.of(weaker, unmodeled, missingFlag, invalid, best));
        SynComResult result = service.recommend(request());
        assertEquals(List.of(1, 2), result.getRanking().stream().map(SynComResult.RankedStrain::getId).toList());
        assertEquals(1, result.getRanking().get(0).getCloseness());
        assertEquals(0, result.getRanking().get(1).getCloseness());
        assertEquals(2, result.getCandidateSize());
        assertNull(result.getSyncom());
    }

    @Test
    void limitsGeneticAlgorithmToTopTwentyAndBreaksTiesById() {
        List<MicrobialStrainPro> strains = new ArrayList<>();
        for (int id = 25; id >= 1; id--) strains.add(strain(id, "Soil"));
        when(strainMapper.list(any())).thenReturn(strains);
        SynComResult result = service.recommend(request());
        assertEquals(25, result.getRanking().size());
        assertEquals(20, result.getCandidateSize());
        assertEquals(1, result.getRanking().get(0).getId());
        assertEquals(5, result.getSyncom().getMembers().size());
        assertTrue(result.getSyncom().getMembers().stream().allMatch(s -> s.getId() <= 20));
    }

    @Test
    void requiresBothTargetsAndNeverUsesCropConductivityAsConcentration() {
        SynComRequest noPh = request();
        noPh.setPh(null);
        assertThrows(IllegalArgumentException.class, () -> service.recommend(noPh));
        SynComRequest noSalt = request();
        noSalt.setSalinity(null);
        noSalt.setCrop("Wheat");
        assertThrows(IllegalArgumentException.class, () -> service.recommend(noSalt));
        verifyNoInteractions(strainMapper);
    }

    @Test
    void missingPgprInTopTwentyDoesNotPullInLowerRankedStrains() {
        List<MicrobialStrainPro> strains = new ArrayList<>();
        for (int id = 1; id <= 25; id++) {
            MicrobialStrainPro row = strain(id, "Soil");
            if (id <= 16) row.setAccDeaminase(null);
            strains.add(row);
        }
        when(strainMapper.list(any())).thenReturn(strains);
        SynComResult result = service.recommend(request());
        assertEquals(20, result.getCandidateSize());
        assertEquals(List.of(17,18,19,20), result.getOptimizationCandidateIds());
        assertEquals(16, result.getExcludedPgprIds().size());
        assertEquals("INSUFFICIENT_DATA", result.getOptimizationStatus());
        assertNull(result.getSyncom());
    }

    @Test
    void returnsEmptyRankingWhenNoEligibleStrainsExist() {
        when(strainMapper.list(any())).thenReturn(List.of());
        SynComResult result = service.recommend(request());
        assertTrue(result.getRanking().isEmpty());
        assertEquals(0, result.getCandidateSize());
        assertTrue(result.getEnvironmentWeights().isEmpty());
    }

    private SynComRequest request() {
        SynComRequest request = new SynComRequest();
        request.setPh(new BigDecimal("7"));
        request.setSalinity(new BigDecimal("2"));
        return request;
    }

    private MicrobialStrainPro strain(int id, String source) {
        MicrobialStrainPro strain = new MicrobialStrainPro();
        strain.setId(id);
        strain.setIsmodel(1);
        strain.setIaaProduction(BigDecimal.ONE);
        strain.setPhosphateSolubilization(BigDecimal.ONE);
        strain.setNitrogenFixation(BigDecimal.ONE);
        strain.setEpsProduction(BigDecimal.ONE);
        strain.setAccDeaminase(BigDecimal.ONE);
        strain.setIsolationSourceLevel1(source);
        strain.setPhGrowthMin(new BigDecimal("5"));
        strain.setPhGrowthMax(new BigDecimal("9"));
        strain.setPhOptimumMin(new BigDecimal("6"));
        strain.setPhOptimumMax(new BigDecimal("8"));
        strain.setSaltGrowthMin(BigDecimal.ZERO);
        strain.setSaltGrowthMax(new BigDecimal("5"));
        strain.setSaltOptimumMin(BigDecimal.ONE);
        strain.setSaltOptimumMax(new BigDecimal("3"));
        return strain;
    }
}

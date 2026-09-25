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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SynComServiceImplTest {
    @Mock
    private StrainMapper strainMapper;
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
    }

    private MicrobialStrainPro strain(int id, String source) {
        MicrobialStrainPro strain = new MicrobialStrainPro();
        strain.setId(id);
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

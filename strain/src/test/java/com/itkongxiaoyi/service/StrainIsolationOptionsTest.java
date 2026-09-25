package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.mapper.MicrobialStrainProMapper;
import com.itkongxiaoyi.service.impl.StrainServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StrainIsolationOptionsTest {
    @Mock private MicrobialStrainProMapper mapper;
    @InjectMocks private StrainServiceImpl service;

    @BeforeEach
    void data() {
        when(mapper.findIsolationSourceRows()).thenReturn(List.of(
                source("Environmental", "Soil", "Wheat"),
                source("Environmental", "Soil", "Rice"),
                source("Plant", "Root", "Wheat"),
                source("Water", "Marine", "Ocean"),
                source("Water", "Marine", "Ocean"),
                source(null, null, "Unknown habitat")));
    }

    @Test
    void startsWithAllLevelsAvailableIncludingRecordsWithoutParents() {
        Map<String, Object> result = service.isolationSourceOptions(null, null, null);
        assertEquals(Set.of("Environmental", "Plant", "Water"), result.get("level1"));
        assertEquals(Set.of("Soil", "Root", "Marine"), result.get("level2"));
        assertEquals(Set.of("Wheat", "Rice", "Ocean", "Unknown habitat"), result.get("level3"));
        assertEquals(6, result.get("matchedCount"));
        assertFalse(result.containsKey("uniqueSource"));
    }

    @Test
    void thirdLevelRestrictsBothOtherLevels() {
        Map<String, Object> result = service.isolationSourceOptions(null, null, "Wheat");
        assertEquals(Set.of("Environmental", "Plant"), result.get("level1"));
        assertEquals(Set.of("Soil", "Root"), result.get("level2"));
        assertEquals(2, result.get("matchedCount"));
        assertFalse(result.containsKey("uniqueSource"));
    }

    @Test
    void anyTwoLevelsConstrainTheRemainingLevelAndCompleteOneStrain() {
        Map<String, Object> result = service.isolationSourceOptions(null, "Root", "Wheat");
        assertEquals(Set.of("Plant"), result.get("level1"));
        assertEquals(1, result.get("matchedCount"));
        assertEquals(Map.of("level1", "Plant", "level2", "Root", "level3", "Wheat"),
                result.get("uniqueSource"));
        assertEquals(Set.of("Rice", "Wheat"),
                service.isolationSourceOptions("Environmental", "Soil", null).get("level3"));
        assertEquals(Set.of("Soil"),
                service.isolationSourceOptions("Environmental", null, "Wheat").get("level2"));
    }

    @Test
    void sharedSourcePathDoesNotMeanOnlyOneStrain() {
        Map<String, Object> result = service.isolationSourceOptions(null, null, "Ocean");
        assertEquals(Set.of("Water"), result.get("level1"));
        assertEquals(Set.of("Marine"), result.get("level2"));
        assertEquals(2, result.get("matchedCount"));
        assertFalse(result.containsKey("uniqueSource"));
    }

    @Test
    void clearingRestoresChoicesAndIncompatibleSelectionsDoNotComplete() {
        assertEquals(0, service.isolationSourceOptions("Plant", "Marine", null).get("matchedCount"));
        assertFalse(service.isolationSourceOptions("Plant", "Marine", null).containsKey("uniqueSource"));
        assertEquals(Set.of("Soil", "Root", "Marine"),
                service.isolationSourceOptions("", "", "").get("level2"));
    }

    private MicrobialStrainPro source(String level1, String level2, String level3) {
        MicrobialStrainPro strain = new MicrobialStrainPro();
        strain.setIsolationSourceLevel1(level1);
        strain.setIsolationSourceLevel2(level2);
        strain.setIsolationSourceLevel3(level3);
        return strain;
    }
}

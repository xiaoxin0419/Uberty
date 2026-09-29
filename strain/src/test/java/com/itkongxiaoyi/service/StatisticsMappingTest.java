package com.itkongxiaoyi.service;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsMappingTest {
    @Test
    void environmentQueriesResolveSharedMappingsWithoutDatabase() throws Exception {
        Configuration configuration = new Configuration();
        // Load statistics first to also exercise deferred cross-namespace result maps.
        for (String name : new String[]{"StatisticsMapper", "SynComMetaMapper"}) {
            String resource = "com/itkongxiaoyi/mapper/" + name + ".xml";
            try (var stream = Resources.getResourceAsStream(resource)) {
                new XMLMapperBuilder(stream, configuration, resource, configuration.getSqlFragments()).parse();
            }
        }
        var crops = configuration.getMappedStatement("com.itkongxiaoyi.mapper.StatisticsMapper.listCropRecords");
        var soils = configuration.getMappedStatement("com.itkongxiaoyi.mapper.StatisticsMapper.listSoilRecords");
        assertTrue(crops.getResultMaps().get(0).getResultMappings().stream()
                .anyMatch(mapping -> "salinityThresholdMin".equals(mapping.getProperty())));
        assertTrue(soils.getResultMaps().get(0).getResultMappings().stream()
                .anyMatch(mapping -> "phMin".equals(mapping.getProperty())));
        assertFalse(crops.getBoundSql(null).getSql().toUpperCase().contains("WHERE"));
        assertFalse(soils.getBoundSql(null).getSql().toUpperCase().contains("WHERE"));
    }

}

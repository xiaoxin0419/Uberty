package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.Statistics;
import com.itkongxiaoyi.mapper.StatisticsMapper;
import com.itkongxiaoyi.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class StatisticsServiceImpl implements StatisticsService {

    @Autowired
    private StatisticsMapper statisticsMapper;

    @Override
    public com.itkongxiaoyi.entity.EnvironmentCatalog getEnvironmentCatalog() {
        return new com.itkongxiaoyi.entity.EnvironmentCatalog(
                statisticsMapper.listCropRecords(), statisticsMapper.listSoilRecords());
    }

    @Override
    public Statistics getStatistics() {
        Statistics stats = new Statistics();
        stats.setStrains(statisticsMapper.countStrains());
        
        // 分类统计
        stats.setDomainCount(statisticsMapper.countDomains());
        stats.setPhylumCount(statisticsMapper.countPhylums());
        stats.setClassCount(statisticsMapper.countClasses());
        stats.setOrderCount(statisticsMapper.countOrders());
        stats.setFamilyCount(statisticsMapper.countFamilies());
        stats.setGenusCount(statisticsMapper.countGenus());
        stats.setSpeciesCount(statisticsMapper.countSpecies());
        
        return stats;
    }
}

package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.Dashboard;
import com.itkongxiaoyi.mapper.DashboardMapper;
import com.itkongxiaoyi.service.IDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DashboardServiceImpl implements IDashboardService {
    
    @Autowired
    private DashboardMapper dashboardMapper;
    
    @Override
    public Dashboard getDashboardData() {
        Dashboard dashboard = new Dashboard();
        
        // 总数量
        dashboard.setStrains(dashboardMapper.countAll());
        
        // 模式菌株
        dashboard.setTypeStrainYes(dashboardMapper.countTypeStrainYes());
        dashboard.setTypeStrainNo(dashboardMapper.countTypeStrainNo());
        
        // 运动性
        dashboard.setMotilityYes(dashboardMapper.countMotilityYes());
        dashboard.setMotilityNo(dashboardMapper.countMotilityNo());
        
        // 培养基生长
        dashboard.setMediumGrowthYes(dashboardMapper.countMediumGrowthYes());
        dashboard.setMediumGrowthNo(dashboardMapper.countMediumGrowthNo());
        
        // 芽孢形成
        dashboard.setSporeFormationYes(dashboardMapper.countSporeFormationYes());
        dashboard.setSporeFormationNo(dashboardMapper.countSporeFormationNo());
        
        // 革兰氏染色
        dashboard.setGramPositive(dashboardMapper.countGramPositive());
        dashboard.setGramNegative(dashboardMapper.countGramNegative());
        
        // pH耐受类型（去除Neutrophile）
        dashboard.setAlkaliphile(dashboardMapper.countAlkaliphile());
        dashboard.setAcidophile(dashboardMapper.countAcidophile());
        
        // 氧耐受性（只保留Aerobe和Anaerobe）
        dashboard.setAerobe(dashboardMapper.countAerobe());
        dashboard.setAnaerobe(dashboardMapper.countAnaerobe());
        
        // 大陆分布
        dashboard.setAsia(dashboardMapper.countAsia());
        dashboard.setAfrica(dashboardMapper.countAfrica());
        dashboard.setEurope(dashboardMapper.countEurope());
        dashboard.setNorthAmerica(dashboardMapper.countNorthAmerica());
        dashboard.setSouthAmerica(dashboardMapper.countSouthAmerica());
        dashboard.setOceania(dashboardMapper.countOceania());
        dashboard.setAntarctica(dashboardMapper.countAntarctica());
        
        return dashboard;
    }
}

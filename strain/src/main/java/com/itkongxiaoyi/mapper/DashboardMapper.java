package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.Dashboard;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DashboardMapper {
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max")
    int countAll();
    
    // 模式菌株统计
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE type_strain = 1")
    int countTypeStrainYes();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE type_strain = 0 OR type_strain IS NULL")
    int countTypeStrainNo();
    
    // 运动性统计
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE motility = 1")
    int countMotilityYes();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE motility = 0 OR motility IS NULL")
    int countMotilityNo();
    
    // 培养基生长统计
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE medium_growth = 1")
    int countMediumGrowthYes();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE medium_growth = 0 OR medium_growth IS NULL")
    int countMediumGrowthNo();
    
    // 芽孢形成统计
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE spore_formation = 1")
    int countSporeFormationYes();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE spore_formation = 0 OR spore_formation IS NULL")
    int countSporeFormationNo();
    
    // 革兰氏染色统计
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE gram_stain = 'positive'")
    int countGramPositive();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE gram_stain = 'negative'")
    int countGramNegative();
    
    // pH耐受类型统计（去除Neutrophile）
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE ph_range_type = 'alkaliphile'")
    int countAlkaliphile();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE ph_range_type = 'acidophile'")
    int countAcidophile();
    
    // 氧耐受性统计（只保留Aerobe和Anaerobe）
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE oxygen_tolerance = 'aerobe'")
    int countAerobe();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE oxygen_tolerance = 'anaerobe'")
    int countAnaerobe();
    
    // 大陆分布统计
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'Asia'")
    int countAsia();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'Africa'")
    int countAfrica();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'Europe'")
    int countEurope();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'North America'")
    int countNorthAmerica();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'South America'")
    int countSouthAmerica();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'Oceania'")
    int countOceania();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE continent = 'Antarctica'")
    int countAntarctica();
}

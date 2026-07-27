package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.Statistics;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StatisticsMapper {
    int countStrains();
    int countTypeStrains();
    int countAlkaliphileStrains();
    
    int countDomains();
    int countPhylums();
    int countClasses();
    int countOrders();
    int countFamilies();
    int countGenus();
    int countSpecies();
}

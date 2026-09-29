package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.Statistics;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StatisticsMapper {
    java.util.List<com.itkongxiaoyi.entity.CropTolerance> listCropRecords();
    java.util.List<com.itkongxiaoyi.entity.SoilProperty> listSoilRecords();
    int countStrains();
    
    int countDomains();
    int countPhylums();
    int countClasses();
    int countOrders();
    int countFamilies();
    int countGenus();
    int countSpecies();
}

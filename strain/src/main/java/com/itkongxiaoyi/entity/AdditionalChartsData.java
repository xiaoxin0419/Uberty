package com.itkongxiaoyi.entity;

import lombok.Data;
import java.util.List;

@Data
public class AdditionalChartsData {
    // Isolation Source旭日图数据
    private List<IsolationSourceNode> isolationSourceData;
    
    // Country Map地图数据
    private List<CountryData> countryData;
    
    // Oxygen Tolerance氧耐受性分布
    private List<CategoryItem> oxygenTolerance;
}

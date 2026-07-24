package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.AdditionalChartsData;
import com.itkongxiaoyi.entity.CellFeaturesData;
import com.itkongxiaoyi.entity.TaxonomyData;

public interface IRegistryService {
    TaxonomyData getTaxonomyData();
    CellFeaturesData getCellFeaturesData();
    AdditionalChartsData getAdditionalChartsData();
}

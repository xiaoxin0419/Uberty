package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.CropTolerance;
import com.itkongxiaoyi.entity.SoilProperty;
import com.itkongxiaoyi.entity.SynComRequest;
import com.itkongxiaoyi.entity.SynComResult;

import java.util.List;

/** Gaussian EWM-TOPSIS ranking of modeled strains followed by GA community selection. */
public interface SynComService {

    /**
     * 执行 SynCom 推荐。
     *
     * @param request region, soil, crop, pH and salinity
     * @return 完整推荐结果
     */
    SynComResult recommend(SynComRequest request);



    /**
     * 返回省份列表（来自 soil_properties_info.province 去重）。
     */
    List<String> provinces();

    /**
     * 根据省份模糊查询城市列表（soil_properties_info.city 去重）。
     */
    List<String> citiesByProvince(String province);

    /**
     * 根据省份+城市查询土壤类型及默认 pH 区间。
     */
    List<SoilProperty> soilTypes(String province, String city);

    /**
     * 返回作物列表（crop_tolerance_info 去重，含耐盐阈值）。
     */
    List<CropTolerance> crops();
}

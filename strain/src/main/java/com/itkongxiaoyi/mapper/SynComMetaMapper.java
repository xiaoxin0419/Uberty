package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.CropTolerance;
import com.itkongxiaoyi.entity.SoilProperty;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * SynCom 前端级联元数据 Mapper。
 * 数据源：
 *   soil_properties_info  —— 省份 / 城市 / 土壤类型 / 默认 pH 区间
 *   crop_tolerance_info   —— 作物（含耐盐阈值）
 */
@Mapper
public interface SynComMetaMapper {

    /** 省份列表（去重、按汉字排序） */
    List<String> findDistinctProvinces();

    /** 城市列表（按省份精确/模糊匹配、去重） */
    List<String> findCitiesByProvince(@Param("province") String province);

    /** 某省份+城市的土壤类型及默认 pH 区间 */
    List<SoilProperty> findSoilTypes(@Param("province") String province,
                                     @Param("city") String city);

    /** 作物列表（按 crop_name 去重） */
    List<CropTolerance> findCrops();

    /** 按作物名精确查询单条（用于推导默认盐度阈值） */
    CropTolerance findCropByName(@Param("cropName") String cropName);
}

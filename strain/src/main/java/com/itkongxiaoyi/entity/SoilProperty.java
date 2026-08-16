package com.itkongxiaoyi.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 地区土壤属性（对应 soil_properties_info 表）。
 * 用于 SynCom 前端：省份 → 城市 → 土壤类型 → 默认 pH 区间 的级联下拉。
 */
@Data
public class SoilProperty {
    private Integer id;
    /** 地区编号（对应 Excel 第一列） */
    private Integer regionCode;
    /** 省份，如 福建 */
    private String province;
    /** 城市，如 漳州、泉州 */
    private String city;
    /** 土种名称，如 青底灰泥田 */
    private String soilTypeName;
    /** 土地利用，如 水田、旱地，果园 */
    private String landUse;
    /** 默认 pH 区间字符串，如 4.7-6.3 */
    private String defaultPhRange;
    private BigDecimal phMin;
    private BigDecimal phMax;
}

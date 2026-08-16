package com.itkongxiaoyi.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * SynCom 推荐请求。
 * 支持两种输入维度：
 *   A. 地区维度：province + city + soilType + crop（土壤类型提供默认 pH）
 *   B. 隔离源维度：isolationSourceLevel1 / Level2 / Level3
 * ph / salinity 可选；用户输入时优先参与环境打分。
 */
@Data
public class SynComRequest {
    /** 省份，如 福建（来自 soil_properties_info） */
    private String province;
    /** 城市，如 漳州（来自 soil_properties_info） */
    private String city;
    /** 土壤类型名称，如 青底灰泥田（用于推导默认 pH 区间） */
    private String soilType;
    /** 作物名称，如 大麦（来自 crop_tolerance_info，用于耐盐参考） */
    private String crop;

    /** 一级隔离源（环境大类），如 "Soil", "Water", "Plant-associated" 等 */
    private String isolationSourceLevel1;
    /** 二级隔离源（具体生境，如 "Rhizosphere soil", "Marine sediment"） */
    private String isolationSourceLevel2;
    /** 三级隔离源（最细分，如 "Wheat rhizosphere", "Coastal sediment"） */
    private String isolationSourceLevel3;
    /** 用户输入的土壤 pH，可空 */
    private BigDecimal ph;
    /** 用户输入的土壤盐度，可空 */
    private BigDecimal salinity;
}

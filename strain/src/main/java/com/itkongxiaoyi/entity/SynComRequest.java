package com.itkongxiaoyi.entity;

import lombok.Data;

import java.math.BigDecimal;

/** SynCom inputs: region, soil, crop, pH and salinity. */
@Data
public class SynComRequest {
    /** Optional reproducible NSGA-II seed. */
    private Long randomSeed;
    /** 省份，如 福建（来自 soil_properties_info） */
    private String province;
    /** 城市，如 漳州（来自 soil_properties_info） */
    private String city;
    /** 土壤类型名称，如 青底灰泥田（用于推导默认 pH 区间） */
    private String soilType;
    /** 作物名称，如 大麦（来自 crop_tolerance_info，用于耐盐参考） */
    private String crop;

    /** Target soil pH; may be derived from the selected region if absent. */
    private BigDecimal ph;
    /** Required soil salinity in % (w/v), matching strain salt ranges. */
    private BigDecimal salinity;
}

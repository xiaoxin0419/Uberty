package com.itkongxiaoyi.entity;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 作物耐性信息（对应 crop_tolerance_info 表）。
 * 用于 SynCom 前端：作物下拉选项 + 耐盐阈值展示。
 */
@Data
public class CropTolerance {
    private Integer id;
    private String cropName;
    private String scientificName;
    private String cropType;
    private String usagePurpose;
    private String saltTolerance;
    /** 原始耐盐阈值字符串，如 8 / -- / 2-4 */
    private String salinityThresholdRaw;
    private BigDecimal salinityThresholdMin;
    private BigDecimal salinityThresholdMax;
    private String droughtHeatTol;
}

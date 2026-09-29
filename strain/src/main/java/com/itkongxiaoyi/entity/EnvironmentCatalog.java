package com.itkongxiaoyi.entity;

import java.util.List;

/** 统计页的原始作物/地区土壤记录；保留重复名称和缺失值，不误报为物种或面积统计。 */
public record EnvironmentCatalog(List<CropTolerance> crops, List<SoilProperty> soils) {}

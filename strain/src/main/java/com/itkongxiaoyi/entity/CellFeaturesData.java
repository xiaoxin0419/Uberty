package com.itkongxiaoyi.entity;

import lombok.Data;
import java.util.List;

@Data
public class CellFeaturesData {
    // 总特征数量
    private int totalFeatures;
    
    // 细胞长度分布（直方图）
    private List<HistogramItem> cellLength;
    
    // 细胞宽度分布（直方图）
    private List<HistogramItem> cellWidth;
    
    // 菌落大小分布（直方图）
    private List<HistogramItem> colonySize;
    
    // 革兰氏染色分布
    private List<CategoryItem> gramStain;
    
    // 运动能力分布
    private List<CategoryItem> motility;
    
    // 孢子形成分布
    private List<CategoryItem> sporeFormation;
    
    // 细胞形状分布
    private List<CategoryItem> cellShape;
    
    // 鞭毛排列分布
    private List<CategoryItem> flagellaArrangement;
}

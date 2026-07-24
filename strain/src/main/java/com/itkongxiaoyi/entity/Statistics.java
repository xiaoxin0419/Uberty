package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class Statistics {
    private int strains;
    private int typeStrains;
    private int halophileStrains;
    private int alkaliphileStrains;
    
    // 分类统计
    private int domainCount;
    private int phylumCount;
    private int classCount;
    private int orderCount;
    private int familyCount;
    private int genusCount;
    private int speciesCount;
}
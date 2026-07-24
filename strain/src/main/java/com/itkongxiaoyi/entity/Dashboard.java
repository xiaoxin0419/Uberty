package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class Dashboard {
    // 总数量（用于Y轴最大值）
    private int strains;
    
    // ========== 二值字段统计（转为饼图） ==========
    // 模式菌株
    private int typeStrainYes;
    private int typeStrainNo;
    
    // 运动性
    private int motilityYes;
    private int motilityNo;
    
    // 培养基生长
    private int mediumGrowthYes;
    private int mediumGrowthNo;
    
    // 芽孢形成
    private int sporeFormationYes;
    private int sporeFormationNo;
    
    // ========== 多值字段统计 ==========
    // 革兰氏染色分布
    private int gramPositive;
    private int gramNegative;
    
    // pH耐受类型分布（去除Neutrophile）
    private int alkaliphile;
    private int acidophile;
    
    // 氧耐受性分布（只保留Aerobe和Anaerobe）
    private int aerobe;
    private int anaerobe;
    
    // 大陆分布
    private int asia;
    private int africa;
    private int europe;
    private int northAmerica;
    private int southAmerica;
    private int oceania;
    private int antarctica;
}

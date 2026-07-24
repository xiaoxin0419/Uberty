package com.itkongxiaoyi.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MicrobialStrain {
    private int id; // 主键id
    private String scientificName; // 菌株名称
    private String strainNumber; // 菌株编号
    private String domain; // 域
    private String phylum; // 门
    private String classField; // 纲
    private String order; // 目
    private String family; // 科
    private String genus; // 属
    private String species; // 种
    private String fullScientificName; // 完整科学名称
    private String gramStain; // 革兰氏染色
    private String cellLength; // 细胞长度
    private String cellWidth; // 细胞宽度
    private String cellShape; // 细胞形状
    private String motility; // 运动能力
    private String flagellumArrangement; // 鞭毛排列方式
    private String colonySize; // 菌落大小
    private String colonyColor; // 菌落颜色
    private String colonyShape; // 菌落形状
    private String incubationPeriod; // 培养时间（长出菌落所需时间）
    private String mediumName; // 培养基名称（该菌株使用的培养基全称）
    private String mediumGrowth; // 培养基生长情况
    private String tempGrowth; // 生长状况（能否在对应温度下生长）
    private String tempOptimumValue; // 最佳温度范围
    private String tempGrowthValue; // 生长温度范围
    private String phAbility; // pH耐受能力
    private String phOptimumValue; // 最佳pH范围
    private String phGrowthValue; // 生长pH范围
    private String phRangeType; // pH耐受类型
    private String oxygenTolerance; // 氧耐受性
    private String sporeFormation; // 芽孢形成（菌株是否会形成芽孢）
    private String saltType; // 盐类型（测试的是该菌对NaCl的耐受情况）
    private String saltGrowth; // 盐耐受生长性
    private String saltOptimumValue; // 最佳盐度范围
    private String saltGrowthValue; // 生长盐度范围
    private String isolationSourceLevel1; // 一级分类来源
    private String isolationSourceLevel2; // 二级分类来源
    private String isolationSourceLevel3; // 三级分类来源
    private String sampleType; // 样品类型
    private String samplingDate; // 采样日期
    private String geographicLocation; // 地理位置
    private String country; // 国家
    private String countryIso3Code; // 国家 ISO 3 代码
    private String continent; // 大陆
    private Double latitude; // 纬度
    private Double longitude; // 经度
    private String enrichmentCulture; // 富集培养基（分离菌株时，用于富集目标菌的培养基）
    private String enrichmentCultureTemperature; // 富集培养温度(富集培养时的培养温度）
    private String isolationProcedure; // 分离流程
    private String genomeSequencesDescription; // 基因组序列描述
    private String genomeSequencesAssemblyLevel; // 基因组组装水平
    private String genomeSequencesInsdcAccession; // INSDC登录号
    private String genomeSequencesBvBrcAccession; // BV-BRC数据库登录号
    private String genomeSequencesImgAccession; // IMG数据库登录号
    private String genomeSequencesNcbiTaxId; // NCBI分类学ID
    private String sequencesDescription; // 16S rRNA序列描述
    private String sequencesAccession; // 16S序列登录号
    private Integer sequencesLength; // 16S序列长度
    private String sequencesDatabase; // 16S序列数据库链接
    private String sequencesNcbiTaxId; // 16S序列对应的NCBI分类学ID
    private Double gcContent; // GC含量(mol%)
    private String gcContentMethod; // GC含量测定方法
}

package com.itkongxiaoyi.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MicrobialStrainMax {
    private int id;
    private String number; // 自己本库存的菌株编号
    private String scientificName; // 菌株名称
    private String strainNumber; // 其他重要库中的菌株编号
    private Integer typeStrain; // 是否为模式菌株（1是，0否）
    private String domain; // 域
    private String phylum; // 门
    private String classField; // 纲
    private String order; // 目
    private String family; // 科
    private String genus; // 属
    private String species; // 种
    private String fullScientificName; // 完整科学名称
    private String gramStain; // 革兰氏染色(positive/negative)
    private Double cellLengthMin; // 细胞长度最小值 (μm)
    private Double cellLengthMax; // 细胞长度最大值 (μm)
    private Double cellWidthMin; // 细胞宽度最小值 (μm)
    private Double cellWidthMax; // 细胞宽度最大值 (μm)
    private String cellShape; // 细胞形状
    private Integer motility; // 运动能力（1具有，0不具有）
    private Double motilityConfidence; // AI预测-是否具有运动性置信度
    private String flagellumArrangement; // 鞭毛排列方式
    private Double colonySizeMin; // 菌落大小最小值 (mm)
    private Double colonySizeMax; // 菌落大小最大值 (mm)
    private String colonyColor; // 菌落颜色
    private String colonyShape; // 菌落形状
    private String incubationPeriod; // 培养时间
    private String mediumName; // 培养基全称
    private Integer mediumGrowth; // 在该培养基上能否生长（1能，0不能）
    private String tempGrowth; // 生长状况（菌株能否在对应温度下生长）
    private Double tempOptimumMin; // 最佳生长温度最小值 (℃)
    private Double tempOptimumMax; // 最佳生长温度最大值 (℃)
    private Double tempGrowthMin; // 生长温度范围最小值 (℃)
    private Double tempGrowthMax; // 生长温度范围最大值 (℃)
    private String phAbility; // ph耐受能力（菌株在ph条件下能否生长）
    private Double phOptimumMin; // 最佳pH最小值
    private Double phOptimumMax; // 最佳pH最大值
    private Double phGrowthMin; // 生长pH范围最小值
    private Double phGrowthMax; // 生长pH范围最大值
    private String phRangeType; // pH耐受类型（如嗜碱菌、嗜酸菌）
    private String oxygenTolerance; // 氧耐受性
    private Double oxygenToleranceConfidence; // AI预测-氧耐受性置信度(%)
    private Integer sporeFormation; // 是否形成芽孢（1是，0否）
    private Double sporeFormationConfidence; // AI预测-孢子是否形成置信度(%)
    private String saltType; // 盐类型（通常为NaCl）
    private String saltGrowth; // 盐耐受生长性（在该盐浓度下，菌株是否生长）
    private Double saltOptimumMin; // 最佳盐度最小值 (%, w/v)
    private Double saltOptimumMax; // 最佳盐度最大值 (%, w/v)
    private Double saltGrowthMin; // 生长盐度范围最小值 (%, w/v)
    private Double saltGrowthMax; // 生长盐度范围最大值 (%, w/v)
    private String isolationSourceLevel1; // 一级分类来源
    private String isolationSourceLevel2; // 二级分类来源
    private String isolationSourceLevel3; // 三级分类来源
    private String sampleType; // 样品类型
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date samplingDate; // 采样日期
    private String geographicLocation; // 地理位置
    private String country; // 国家
    private String countryIso3Code; // 国家 ISO 3 代码
    private String continent; // 大陆
    private Double latitude; // 纬度
    private Double longitude; // 经度
    private String enrichmentCulture; // 富集培养基
    private String enrichmentCultureTemperature; // 富集培养温度(℃)
    private String isolationProcedure; // 分离流程
    private String genomeSequencesDescription; // 基因组序列描述
    private String genomeSequencesAssemblyLevel; // 基因组组装水平(如Contig, Complete)
    private String genomeSequencesInsdcAccession; // INSDC登录号
    private String insdcAccessionLink; // INSDC登录号链接
    private String genomeSequencesBvBrcAccession; // BV-BRC数据库登录号
    private String bvBrcAccessionLink; // BV-BRC登录号链接
    private String genomeSequencesImgAccession; // IMG数据库登录号
    private String imgAccessionLink; // IMG登录号链接
    private String genomeSequencesNcbiTaxId; // NCBI分类学ID
    private String ncbiTaxLinkGenome; // NCBI分类学链接
    private String sequencesDescription16s; // 16S rRNA序列描述
    private String sequencesAccession16s; // 16S序列登录号
    private Integer sequencesLength16s; // 16S序列长度(bp)
    private String sequencesDatabase16s; // 16S序列数据库链接
    private String sequencesNcbiTaxId16s; // 16S序列对应的NCBI分类学ID
    private String ncbiTaxLink16s; // NCBI分类学链接
    private Double gcContent; // GC含量(mol%)
    private String gcContentMethod; // GC含量测定方法
}
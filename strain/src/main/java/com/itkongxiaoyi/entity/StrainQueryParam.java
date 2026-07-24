package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class StrainQueryParam {

    private Integer page = 1;       //页码
    private Integer pageSize = 10;  //每页展示记录数
    private String scientificName;  //菌株名称（模糊查询）
    private String strainNumber;  //其他重要库中的菌株编号（模糊查询）
    private String strainId;  //本库存的菌株编号（模糊查询）
    private String domain;  //域
    private String phylum;  //门
    private String classField;  //纲
    private String order;  //目
    private String family;  //科
    private String genus;  //属
    private String species;  //种
    private String gramStain;  //革兰氏染色
    private String cellShape;  //细胞形状
    private String motility;  //运动能力
    private String oxygenTolerance;  //氧耐受性
    private String country;  //国家
    private String continent;  //大陆
    private String isolationSourceLevel1;  //一级分类来源
    private String isolationSourceLevel2;  //二级分类来源
    private String isolationSourceLevel3;  //三级分类来源
    private String sampleType;  //样品类型
    private String samplingDate;  //采样日期
    private String geographicLocation;  //地理位置
    private String countryIso3Code;  //国家 ISO 3 代码
    private String latitude;  //纬度
    private String longitude;  //经度

}


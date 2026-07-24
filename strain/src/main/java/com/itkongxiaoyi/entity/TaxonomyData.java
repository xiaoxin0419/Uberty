package com.itkongxiaoyi.entity;

import lombok.Data;
import java.util.List;

@Data
public class TaxonomyData {
    // 总Strains数量
    private int totalStrains;
    
    // 各分类级别的统计
    private int phylumCount;
    private int classCount;
    private int orderCount;
    private int familyCount;
    private int genusCount;
    private int speciesCount;
    
    // 各分类级别的详细数据
    private List<TaxonomyItem> phylum;
    private List<TaxonomyItem> classLevel;
    private List<TaxonomyItem> order;
    private List<TaxonomyItem> family;
    private List<TaxonomyItem> genus;
    private List<TaxonomyItem> species;
    private List<TaxonomyItem> typeStrains;
}

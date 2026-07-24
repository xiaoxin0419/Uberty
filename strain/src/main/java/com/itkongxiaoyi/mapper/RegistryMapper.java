package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.CategoryItem;
import com.itkongxiaoyi.entity.CountryData;
import com.itkongxiaoyi.entity.HistogramItem;
import com.itkongxiaoyi.entity.IsolationSourceNode;
import com.itkongxiaoyi.entity.TaxonomyItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RegistryMapper {
    
    // ========== Taxonomy 统计 ==========
    
    // 总Strains数量
    @Select("SELECT COUNT(*) FROM microbial_strains_max")
    int countAll();
    
    // Phylum统计
    @Select("SELECT phylum as name, COUNT(*) as value FROM microbial_strains_max " +
            "WHERE phylum IS NOT NULL AND phylum != '' " +
            "GROUP BY phylum ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByPhylum();
    
    @Select("SELECT COUNT(DISTINCT phylum) FROM microbial_strains_max " +
            "WHERE phylum IS NOT NULL AND phylum != ''")
    int countPhylumDistinct();
    
    // Class统计
    @Select("SELECT class as name, COUNT(*) as value FROM microbial_strains_max " +
            "WHERE class IS NOT NULL AND class != '' " +
            "GROUP BY class ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByClass();
    
    @Select("SELECT COUNT(DISTINCT class) FROM microbial_strains_max " +
            "WHERE class IS NOT NULL AND class != ''")
    int countClassDistinct();
    
    // Order统计
    @Select("SELECT `order` as name, COUNT(*) as value FROM microbial_strains_max " +
            "WHERE `order` IS NOT NULL AND `order` != '' " +
            "GROUP BY `order` ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByOrder();
    
    @Select("SELECT COUNT(DISTINCT `order`) FROM microbial_strains_max " +
            "WHERE `order` IS NOT NULL AND `order` != ''")
    int countOrderDistinct();
    
    // Family统计
    @Select("SELECT family as name, COUNT(*) as value FROM microbial_strains_max " +
            "WHERE family IS NOT NULL AND family != '' " +
            "GROUP BY family ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByFamily();
    
    @Select("SELECT COUNT(DISTINCT family) FROM microbial_strains_max " +
            "WHERE family IS NOT NULL AND family != ''")
    int countFamilyDistinct();
    
    // Genus统计
    @Select("SELECT genus as name, COUNT(*) as value FROM microbial_strains_max " +
            "WHERE genus IS NOT NULL AND genus != '' " +
            "GROUP BY genus ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByGenus();
    
    @Select("SELECT COUNT(DISTINCT genus) FROM microbial_strains_max " +
            "WHERE genus IS NOT NULL AND genus != ''")
    int countGenusDistinct();
    
    // Species统计（使用full_scientific_name）
    @Select("SELECT COALESCE(full_scientific_name, scientific_name, species) as name, COUNT(*) as value " +
            "FROM microbial_strains_max " +
            "WHERE species IS NOT NULL AND species != '' " +
            "GROUP BY full_scientific_name, scientific_name, species " +
            "ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countBySpecies();
    
    @Select("SELECT COUNT(DISTINCT species) FROM microbial_strains_max " +
            "WHERE species IS NOT NULL AND species != ''")
    int countSpeciesDistinct();
    
    // Type Strains统计（模式菌株 vs 非模式菌株）
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE type_strain = 1")
    int countTypeStrainsYes();
    
    @Select("SELECT COUNT(*) FROM microbial_strains_max WHERE type_strain = 0 OR type_strain IS NULL")
    int countTypeStrainsNo();
    
    // ========== Cell Features 统计 ==========

    // 1. 细胞长度分布（按中间值统计，保留1位小数）
    @Select("SELECT " +
            "ROUND((cell_length_max + cell_length_min) / 2, 1) as value, " +
            "COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "WHERE cell_length_max IS NOT NULL " +
            "  AND cell_length_min IS NOT NULL " +
            "  AND (cell_length_max + cell_length_min) > 0 " +
            "GROUP BY value " +
            "ORDER BY value")
    List<HistogramItem> countCellLengthDistribution();

    // 2. 细胞宽度分布（按中间值统计，保留1位小数）
    @Select("SELECT " +
            "ROUND((cell_width_max + cell_width_min) / 2, 1) as value, " +
            "COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "WHERE cell_width_max IS NOT NULL " +
            "  AND cell_width_min IS NOT NULL " +
            "  AND (cell_width_max + cell_width_min) > 0 " +
            "GROUP BY value " +
            "ORDER BY value")
    List<HistogramItem> countCellWidthDistribution();

    // 3. 菌落大小分布（按中间值统计，保留1位小数）
    @Select("SELECT " +
            "ROUND((colony_size_max + colony_size_min) / 2, 1) as value, " +
            "COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "WHERE colony_size_max IS NOT NULL " +
            "  AND colony_size_min IS NOT NULL " +
            "  AND (colony_size_max + colony_size_min) > 0 " +
            "GROUP BY value " +
            "ORDER BY value")
    List<HistogramItem> countColonySizeDistribution();
    
    // 革兰氏染色分布
    @Select("SELECT COALESCE(gram_stain, 'Unknown') as type, COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "GROUP BY gram_stain ORDER BY count DESC")
    List<CategoryItem> countGramStain();
    
    // 运动能力分布
    @Select("SELECT CASE WHEN motility = 1 THEN 'Motile' ELSE 'Non-motile' END as type, " +
            "COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "GROUP BY motility ORDER BY count DESC")
    List<CategoryItem> countMotility();
    
    // 孢子形成分布
    @Select("SELECT CASE WHEN spore_formation = 1 THEN 'Sporulating' ELSE 'Non-sporulating' END as type, " +
            "COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "GROUP BY spore_formation ORDER BY count DESC")
    List<CategoryItem> countSporeFormation();
    
    // 细胞形状分布
    @Select("SELECT COALESCE(cell_shape, 'Unknown') as type, COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "GROUP BY cell_shape ORDER BY count DESC")
    List<CategoryItem> countCellShape();

    // 鞭毛排列分布 (修改：空值显示为 'Unknown')
    @Select("SELECT COALESCE(flagellum_arrangement, 'Unknown') as type, COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "GROUP BY flagellum_arrangement ORDER BY count DESC")
    List<CategoryItem> countFlagellaArrangement();
    
    // Cell Features总数
    @Select("SELECT COUNT(*) FROM microbial_strains_max " +
            "WHERE cell_length_max IS NOT NULL OR cell_width_max IS NOT NULL " +
            "OR colony_size_max IS NOT NULL OR cell_shape IS NOT NULL")
    int countCellFeatures();
    
    // ========== 新图表：Isolation Source 层级数据 ==========
    // 获取一级分类
    @Select("SELECT isolation_source_level_1 as name, COUNT(*) as value " +
            "FROM microbial_strains_max " +
            "WHERE isolation_source_level_1 IS NOT NULL AND isolation_source_level_1 != '' " +
            "GROUP BY isolation_source_level_1 ORDER BY value DESC")
    List<TaxonomyItem> countIsolationSourceLevel1();
    
    // 获取二级分类（按一级分类分组）
    @Select("SELECT isolation_source_level_2 as name, COUNT(*) as value " +
            "FROM microbial_strains_max " +
            "WHERE isolation_source_level_1 = #{level1} " +
            "AND isolation_source_level_2 IS NOT NULL AND isolation_source_level_2 != '' " +
            "GROUP BY isolation_source_level_2 ORDER BY value DESC")
    List<TaxonomyItem> countIsolationSourceLevel2ByLevel1(@Param("level1") String level1);
    
    // 获取三级分类（按二级分类分组）
    @Select("SELECT isolation_source_level_3 as name, COUNT(*) as value " +
            "FROM microbial_strains_max " +
            "WHERE isolation_source_level_2 = #{level2} " +
            "AND isolation_source_level_3 IS NOT NULL AND isolation_source_level_3 != '' " +
            "GROUP BY isolation_source_level_3 ORDER BY value DESC")
    List<TaxonomyItem> countIsolationSourceLevel3ByLevel2(@Param("level2") String level2);
    
    // ========== 新图表：Country 分布 ==========
    @Select("SELECT country as name, COALESCE(country_iso_3_code, country) as code, COUNT(*) as value " +
            "FROM microbial_strains_max " +
            "WHERE country IS NOT NULL AND country != '' " +
            "GROUP BY country, country_iso_3_code ORDER BY value DESC")
    List<CountryData> countByCountry();
    
    // ========== 新图表：Oxygen Tolerance（氧耐受性） ==========
    // 氧气耐受性分布 (修改：空值统一归类为 'Unknown')
    // 氧气耐受性分布 (修改：过滤掉空值，只统计有明确记录的数据)
    @Select("SELECT COALESCE(NULLIF(oxygen_tolerance, ''), 'Unknown') as type, COUNT(*) as count " +
            "FROM microbial_strains_max " +
            "WHERE oxygen_tolerance IS NOT NULL AND oxygen_tolerance != '' " +
            "GROUP BY COALESCE(NULLIF(oxygen_tolerance, ''), 'Unknown') " +
            "ORDER BY count DESC")
    List<CategoryItem> countOxygenTolerance();
}

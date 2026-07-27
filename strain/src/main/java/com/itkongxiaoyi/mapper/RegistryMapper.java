package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.TaxonomyItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RegistryMapper {
    @Select("SELECT COUNT(*) FROM microbial_strains_pro")
    int countAll();

    @Select("SELECT phylum AS name, COUNT(*) AS value FROM microbial_strains_pro WHERE phylum IS NOT NULL AND phylum != '' GROUP BY phylum ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByPhylum();

    @Select("SELECT COUNT(DISTINCT phylum) FROM microbial_strains_pro WHERE phylum IS NOT NULL AND phylum != ''")
    int countPhylumDistinct();

    @Select("SELECT class AS name, COUNT(*) AS value FROM microbial_strains_pro WHERE class IS NOT NULL AND class != '' GROUP BY class ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByClass();

    @Select("SELECT COUNT(DISTINCT class) FROM microbial_strains_pro WHERE class IS NOT NULL AND class != ''")
    int countClassDistinct();

    @Select("SELECT `order` AS name, COUNT(*) AS value FROM microbial_strains_pro WHERE `order` IS NOT NULL AND `order` != '' GROUP BY `order` ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByOrder();

    @Select("SELECT COUNT(DISTINCT `order`) FROM microbial_strains_pro WHERE `order` IS NOT NULL AND `order` != ''")
    int countOrderDistinct();

    @Select("SELECT family AS name, COUNT(*) AS value FROM microbial_strains_pro WHERE family IS NOT NULL AND family != '' GROUP BY family ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByFamily();

    @Select("SELECT COUNT(DISTINCT family) FROM microbial_strains_pro WHERE family IS NOT NULL AND family != ''")
    int countFamilyDistinct();

    @Select("SELECT genus AS name, COUNT(*) AS value FROM microbial_strains_pro WHERE genus IS NOT NULL AND genus != '' GROUP BY genus ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countByGenus();

    @Select("SELECT COUNT(DISTINCT genus) FROM microbial_strains_pro WHERE genus IS NOT NULL AND genus != ''")
    int countGenusDistinct();

    @Select("SELECT COALESCE(full_scientific_name, scientific_name, species) AS name, COUNT(*) AS value FROM microbial_strains_pro WHERE species IS NOT NULL AND species != '' GROUP BY full_scientific_name, scientific_name, species ORDER BY value DESC LIMIT 20")
    List<TaxonomyItem> countBySpecies();

    @Select("SELECT COUNT(DISTINCT species) FROM microbial_strains_pro WHERE species IS NOT NULL AND species != ''")
    int countSpeciesDistinct();

    @Select("SELECT COUNT(*) FROM microbial_strains_pro WHERE type_strain = 1")
    int countTypeStrainsYes();

    @Select("SELECT COUNT(*) FROM microbial_strains_pro WHERE type_strain = 0 OR type_strain IS NULL")
    int countTypeStrainsNo();
}

package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MicrobialStrainProMapper {
    List<MicrobialStrainPro> findAll();
    int findMaxNumericNumber();
    int batchInsert(@Param("strains") List<MicrobialStrainPro> strains);

    /**
     * Distinct list of isolation source levels for autocomplete. Pass the
     * {@code levels} collection (each item 1, 2 or 3) to choose which levels
     * to query. The parent filters ({@code level1}, {@code level2}) and the
     * fuzzy {@code keyword} are optional.
     */
    List<String> findDistinctIsolationSourceLevels(@Param("levels") List<Integer> levels,
                                                   @Param("level1") String level1,
                                                   @Param("level2") String level2,
                                                   @Param("keyword") String keyword);
}

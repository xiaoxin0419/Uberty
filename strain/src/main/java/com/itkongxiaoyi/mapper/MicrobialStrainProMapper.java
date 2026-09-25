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

    List<MicrobialStrainPro> findIsolationSourceRows();
}

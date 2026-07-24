package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.MicrobialStrainMax;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StrainBatchMapper {
    int batchInsert(@Param("strains") List<MicrobialStrainMax> strains);

}

package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MicrobialStrainProMapper {
    List<MicrobialStrainPro> findAll();
}

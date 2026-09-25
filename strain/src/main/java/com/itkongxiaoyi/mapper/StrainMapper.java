package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.StrainQueryParam;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StrainMapper {
    List<MicrobialStrainPro> list(StrainQueryParam param);

}

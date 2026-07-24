package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.MicrobialStrainMax;
import com.itkongxiaoyi.entity.StrainQueryParam;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface StrainMapper {
    /**
     * 列表查询
     *
     * @return
     */
    List<MicrobialStrainMax> list(StrainQueryParam param);


}

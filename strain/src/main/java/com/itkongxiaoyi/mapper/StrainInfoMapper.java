package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.StrainInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StrainInfoMapper {
    int batchInsert(@Param("list") List<StrainInfo> list);

    List<StrainInfo> findAll();

    List<StrainInfo> findByIsYes(@Param("value") int value);
}

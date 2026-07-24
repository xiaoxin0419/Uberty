package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.NcbiData;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NcbiDataMapper {
    int batchInsert(@Param("list") List<NcbiData> list);
}

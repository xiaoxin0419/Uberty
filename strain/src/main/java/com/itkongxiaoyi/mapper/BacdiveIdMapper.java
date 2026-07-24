package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.BacdiveId;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BacdiveIdMapper {
    int batchInsert(@Param("list") List<BacdiveId> list);
}

package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.Halodom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface HalodomMapper {
    int batchInsert(@Param("list") List<Halodom> list);

    List<Halodom> findAll();

    List<Halodom> findByIsYes(@Param("value") int value);

    List<Halodom> findByIsNotYes();
}

package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.Text;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface TextMapper {
    List<Text> findAll();
}

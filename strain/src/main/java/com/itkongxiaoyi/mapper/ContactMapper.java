package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.Contact;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ContactMapper {
    Contact getEmail();
}
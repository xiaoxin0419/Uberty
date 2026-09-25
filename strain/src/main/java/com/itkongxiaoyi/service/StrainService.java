package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.StrainQueryParam;


import java.util.Map;

public interface StrainService {

    /**
     * 分页查询
     */
    PageBean page(StrainQueryParam param);

    Map<String, Object> isolationSourceOptions(String level1, String level2, String level3);
}

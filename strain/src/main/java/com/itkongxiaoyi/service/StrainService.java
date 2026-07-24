package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.MicrobialStrainMax;
import com.itkongxiaoyi.entity.StrainQueryParam;

import java.util.List;

public interface StrainService {

    /**
     * 分页查询
     */
    PageBean page(StrainQueryParam param);



}

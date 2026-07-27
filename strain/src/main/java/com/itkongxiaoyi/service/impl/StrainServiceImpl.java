package com.itkongxiaoyi.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.StrainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StrainServiceImpl implements StrainService {
    @Autowired
    private StrainMapper strainMapper;

    @Override
    public PageBean page(StrainQueryParam param) {
        if (param.getPage() == null || param.getPageSize() == null) {
            param.setPage(1);
            param.setPageSize(10);
        }
        PageHelper.startPage(param.getPage(), param.getPageSize());
        List<MicrobialStrainPro> strains = strainMapper.list(param);
        Page<MicrobialStrainPro> page = (Page<MicrobialStrainPro>) strains;
        return new PageBean(page.getTotal(), page.getResult());
    }
}

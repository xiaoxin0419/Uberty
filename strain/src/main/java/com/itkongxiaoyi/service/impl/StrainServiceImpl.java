package com.itkongxiaoyi.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.MicrobialStrainMax;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.StrainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 菌株管理服务实现类
 */
@Slf4j
@Service
public class StrainServiceImpl implements StrainService {
    @Autowired
    private StrainMapper strainMapper;


    @Override
    public PageBean page(StrainQueryParam param) {
        if (param.getPage() == null || param.getPageSize() == null){
            param.setPage(1);
            param.setPageSize(10);
        }
        //1.设置分页参数
        PageHelper.startPage(param.getPage(), param.getPageSize());

        //2.调用mapper的列表查询方法
        List<MicrobialStrainMax> strains = strainMapper.list(param);
        Page<MicrobialStrainMax> p = (Page<MicrobialStrainMax>) strains;        //强转对象，Page继承了ArrayList

        //3.封装PageBean对象并返回
        return new PageBean(p.getTotal(), p.getResult());
    }

}

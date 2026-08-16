package com.itkongxiaoyi.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.mapper.MicrobialStrainProMapper;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.StrainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StrainServiceImpl implements StrainService {
    @Autowired
    private StrainMapper strainMapper;
    @Autowired
    private MicrobialStrainProMapper microbialStrainProMapper;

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

    @Override
    public List<String> suggestIsolationSources(List<Integer> levels,
                                                String level1,
                                                String level2,
                                                String keyword) {
        if (levels == null || levels.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return microbialStrainProMapper.findDistinctIsolationSourceLevels(
                levels,
                trimToNull(level1),
                trimToNull(level2),
                trimToNull(keyword)
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

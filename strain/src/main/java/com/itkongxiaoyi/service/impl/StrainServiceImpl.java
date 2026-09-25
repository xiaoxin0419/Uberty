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
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.LinkedHashMap;
import java.util.Arrays;
import java.util.Objects;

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
    public Map<String, Object> isolationSourceOptions(String level1, String level2, String level3) {
        String[] selected = {trimToNull(level1), trimToNull(level2), trimToNull(level3)};
        List<Set<String>> options = List.of(
                new TreeSet<>(), new TreeSet<>(), new TreeSet<>());
        int matchedCount = 0;
        String[] unique = null;
        for (MicrobialStrainPro strain : microbialStrainProMapper.findIsolationSourceRows()) {
            String[] values = {strain.getIsolationSourceLevel1(), strain.getIsolationSourceLevel2(),
                    strain.getIsolationSourceLevel3()};
            boolean[] matches = new boolean[3];
            for (int i = 0; i < 3; i++) {
                matches[i] = selected[i] == null || selected[i].equals(values[i]);
            }
            for (int i = 0; i < 3; i++) {
                // A level is constrained by both other levels, never by itself.
                if (matches[(i + 1) % 3] && matches[(i + 2) % 3]
                        && values[i] != null && !values[i].isBlank()) {
                    options.get(i).add(values[i]);
                }
            }
            if (matches[0] && matches[1] && matches[2]) {
                matchedCount++;
                unique = values;
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < 3; i++) result.put("level" + (i + 1), options.get(i));
        result.put("matchedCount", matchedCount);
        if (matchedCount == 1 && Arrays.stream(selected).anyMatch(Objects::nonNull)) {
            Map<String, String> remaining = new LinkedHashMap<>();
            for (int i = 0; i < 3; i++) remaining.put("level" + (i + 1), unique[i]);
            result.put("uniqueSource", remaining);
        }
        return result;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.service.StrainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/strain")
public class StrainApiController {
    @Autowired
    private StrainService strainService;

    @GetMapping("/page")
    public Result page(StrainQueryParam param) {
        trim(param);
        PageBean pageBean = strainService.page(param);
        return Result.success(pageBean);
    }

    @PostMapping("/advanced")
    public Result advanced(@RequestBody StrainQueryParam param) {
        trim(param);
        return Result.success(strainService.page(param));
    }

    @GetMapping("/isolation-sources")
    public Result isolationSources(@RequestParam(required = false) String level1,
                                   @RequestParam(required = false) String level2,
                                   @RequestParam(required = false) String level3) {
        return Result.success(strainService.isolationSourceOptions(level1, level2, level3));
    }

    private void trim(StrainQueryParam param) {
        param.setKeyword(trimValue(param.getKeyword()));
        param.setScientificName(trimValue(param.getScientificName()));
        param.setStrainNumber(trimValue(param.getStrainNumber()));
        param.setStrainId(trimValue(param.getStrainId()));
        param.setDomain(trimValue(param.getDomain()));
        param.setPhylum(trimValue(param.getPhylum()));
        param.setClassField(trimValue(param.getClassField()));
        param.setOrder(trimValue(param.getOrder()));
        param.setFamily(trimValue(param.getFamily()));
        param.setGenus(trimValue(param.getGenus()));
        param.setSpecies(trimValue(param.getSpecies()));
        param.setIsolationSourceLevel1(trimValue(param.getIsolationSourceLevel1()));
        param.setIsolationSourceLevel2(trimValue(param.getIsolationSourceLevel2()));
        param.setIsolationSourceLevel3(trimValue(param.getIsolationSourceLevel3()));
    }

    private String trimValue(String value) {
        return value == null ? null : value.trim();
    }
}

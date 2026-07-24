package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.Result;

import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.service.StrainService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
/**
 * 学生管理控制器
 */
@RestController
@RequestMapping("/api/strain")
public class strainController {

    @Autowired
    private StrainService strainService;
    /**
     * 条件查询菌株信息
     *
     */
    @GetMapping("/page")
    public Result

    page(StrainQueryParam param){
        // 去除所有字符串参数的前后空格（防止空指针异常）
        if (param.getScientificName() != null && !param.getScientificName().isEmpty()) {
            param.setScientificName(param.getScientificName().trim());
        }
        if (param.getStrainNumber() != null && !param.getStrainNumber().isEmpty()) {
            param.setStrainNumber(param.getStrainNumber().trim());
        }
        if (param.getStrainId() != null && !param.getStrainId().isEmpty()) {
            param.setStrainId(param.getStrainId().trim());
        }
        if (param.getDomain() != null && !param.getDomain().isEmpty()) {
            param.setDomain(param.getDomain().trim());
        }
        if (param.getPhylum() != null && !param.getPhylum().isEmpty()) {
            param.setPhylum(param.getPhylum().trim());
        }
        if (param.getClassField() != null && !param.getClassField().isEmpty()) {
            param.setClassField(param.getClassField().trim());
        }
        if (param.getOrder() != null && !param.getOrder().isEmpty()) {
            param.setOrder(param.getOrder().trim());
        }
        if (param.getFamily() != null && !param.getFamily().isEmpty()) {
            param.setFamily(param.getFamily().trim());
        }
        if (param.getGenus() != null && !param.getGenus().isEmpty()) {
            param.setGenus(param.getGenus().trim());
        }
        if (param.getSpecies() != null && !param.getSpecies().isEmpty()) {
            param.setSpecies(param.getSpecies().trim());
        }
        if (param.getGramStain() != null && !param.getGramStain().isEmpty()) {
            param.setGramStain(param.getGramStain().trim());
        }
        if (param.getCellShape() != null && !param.getCellShape().isEmpty()) {
            param.setCellShape(param.getCellShape().trim());
        }
        if (param.getMotility() != null && !param.getMotility().isEmpty()) {
            param.setMotility(param.getMotility().trim());
        }
        if (param.getOxygenTolerance() != null && !param.getOxygenTolerance().isEmpty()) {
            param.setOxygenTolerance(param.getOxygenTolerance().trim());
        }
        if (param.getCountry() != null && !param.getCountry().isEmpty()) {
            param.setCountry(param.getCountry().trim());
        }
        if (param.getContinent() != null && !param.getContinent().isEmpty()) {
            param.setContinent(param.getContinent().trim());
        }
        if (param.getIsolationSourceLevel1() != null && !param.getIsolationSourceLevel1().isEmpty()) {
            param.setIsolationSourceLevel1(param.getIsolationSourceLevel1().trim());
        }
        if (param.getIsolationSourceLevel2() != null && !param.getIsolationSourceLevel2().isEmpty()) {
            param.setIsolationSourceLevel2(param.getIsolationSourceLevel2().trim());
        }
        if (param.getIsolationSourceLevel3() != null && !param.getIsolationSourceLevel3().isEmpty()) {
            param.setIsolationSourceLevel3(param.getIsolationSourceLevel3().trim());
        }
        if (param.getSampleType() != null && !param.getSampleType().isEmpty()) {
            param.setSampleType(param.getSampleType().trim());
        }
        if (param.getSamplingDate() != null && !param.getSamplingDate().isEmpty()) {
            param.setSamplingDate(param.getSamplingDate().trim());
        }
        if (param.getGeographicLocation() != null && !param.getGeographicLocation().isEmpty()) {
            param.setGeographicLocation(param.getGeographicLocation().trim());
        }
        if (param.getCountryIso3Code() != null && !param.getCountryIso3Code().isEmpty()) {
            param.setCountryIso3Code(param.getCountryIso3Code().trim());
        }
        if (param.getLatitude() != null && !param.getLatitude().isEmpty()) {
            param.setLatitude(param.getLatitude().trim());
        }
        if (param.getLongitude() != null && !param.getLongitude().isEmpty()) {
            param.setLongitude(param.getLongitude().trim());
        }
        
        log.info("分页查询：scientificName={}, strainNumber={}, number={}, page={}",
                param.getScientificName(), param.getStrainNumber(), param.getStrainId(), param.getPage());
        PageBean pageBean = strainService.page(param);
        return Result.success(pageBean);
    }

}


package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.entity.SoilProperty;
import com.itkongxiaoyi.entity.SynComRequest;
import com.itkongxiaoyi.entity.SynComResult;
import com.itkongxiaoyi.service.SynComService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SynCom（合成微生物菌群）推荐接口。
 *
 * 前端 axios baseURL = '/api'，vite proxy 会把 '/api' 去掉，
 * 因此本控制器直接挂在 /syncom 上，最终对外仍是
 *   GET  /api/syncom/meta               返回省份列表 + 作物列表
 *   GET  /api/syncom/cities?province=   根据省份模糊查询城市
 *   GET  /api/syncom/soil-types         根据省份+城市查询土壤类型与默认 pH
 *   GET  /api/syncom/isolation-sources  隔离源联动字典（任选一级即过滤其余级别，三级顺序无关）
 *   POST /api/syncom/recommend          执行推荐
 */
@RestController
@RequestMapping("/syncom")
public class SynComController {

    @Autowired
    private SynComService synComService;

    @GetMapping("/meta")
    public Result meta() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("provinces", synComService.provinces());
        data.put("crops", synComService.crops());
        return Result.success(data);
    }

    @GetMapping("/cities")
    public Result cities(@RequestParam(required = false) String province) {
        List<String> cities = synComService.citiesByProvince(province);
        return Result.success(cities);
    }

    @GetMapping("/soil-types")
    public Result soilTypes(@RequestParam(required = false) String province,
                            @RequestParam(required = false) String city) {
        List<SoilProperty> soilTypes = synComService.soilTypes(province, city);
        return Result.success(soilTypes);
    }

    @GetMapping("/isolation-sources")
    public Result isolationSources(@RequestParam(required = false) String level1,
                                   @RequestParam(required = false) String level2,
                                   @RequestParam(required = false) String level3) {
        Map<String, Object> data = synComService.isolationSources(level1, level2, level3);
        return Result.success(data);
    }

    @PostMapping("/recommend")
    public Result recommend(@RequestBody SynComRequest request) {
        if (request == null) {
            return Result.error("request body is required");
        }
        boolean hasIsolation = !isBlank(request.getIsolationSourceLevel1())
                || !isBlank(request.getIsolationSourceLevel2())
                || !isBlank(request.getIsolationSourceLevel3());
        boolean hasRegion = !isBlank(request.getProvince()) && !isBlank(request.getCity());
        boolean hasPh = request.getPh() != null;
        boolean hasSalinity = request.getSalinity() != null;
        boolean hasCrop = !isBlank(request.getCrop());
        if (!hasIsolation && !hasRegion && !hasPh && !hasSalinity && !hasCrop) {
            return Result.error("Please provide at least one input: soil pH, salinity, crop, isolation source, or region");
        }
        try {
            SynComResult result = synComService.recommend(request);
            return Result.success(result);
        } catch (IllegalArgumentException ex) {
            return Result.error(ex.getMessage());
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
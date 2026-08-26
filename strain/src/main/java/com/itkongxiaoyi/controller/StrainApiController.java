package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.service.StrainService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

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

    /**
     * Aggregation endpoint for the isolation-source cascade autocomplete.
     *
     * Example:
     *   GET /api/strain/isolation-sources?levels=1,2,3&level1=Environmental&level2=Soil&keyword=s%
     */
    @GetMapping("/isolation-sources")
    public Result isolationSources(@RequestParam(value = "levels", required = false) String levels,
                                  @RequestParam(value = "level1", required = false) String level1,
                                  @RequestParam(value = "level2", required = false) String level2,
                                  @RequestParam(value = "keyword", required = false) String keyword) {
        List<Integer> parsedLevels = parseLevels(levels);
        List<String> suggestions = strainService.suggestIsolationSources(
                parsedLevels,
                level1,
                level2,
                keyword
        );
        return Result.success(suggestions);
    }

    private List<Integer> parseLevels(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            // Default: return all three levels if the caller did not specify.
            return Arrays.asList(1, 2, 3);
        }
        List<Integer> result = new ArrayList<>();
        for (String part : raw.split(",")) {
            try {
                int v = Integer.parseInt(part.trim());
                if (v >= 1 && v <= 3) result.add(v);
            } catch (NumberFormatException ignored) {
                // skip non-numeric tokens
            }
        }
        if (result.isEmpty()) return Arrays.asList(1, 2, 3);
        return result.stream().distinct().collect(Collectors.toList());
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

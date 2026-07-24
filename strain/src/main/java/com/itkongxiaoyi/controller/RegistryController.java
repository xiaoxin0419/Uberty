package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.AdditionalChartsData;
import com.itkongxiaoyi.entity.CellFeaturesData;
import com.itkongxiaoyi.entity.TaxonomyData;
import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.service.IRegistryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/registry")
public class RegistryController {
    
    @Autowired
    private IRegistryService registryService;
    
    @GetMapping("/taxonomy")
    public Result getTaxonomyData() {
        TaxonomyData data = registryService.getTaxonomyData();
        return Result.success(data);
    }
    
    @GetMapping("/cell-features")
    public Result getCellFeaturesData() {
        CellFeaturesData data = registryService.getCellFeaturesData();
        return Result.success(data);
    }
    
    @GetMapping("/additional-charts")
    public Result getAdditionalChartsData() {
        AdditionalChartsData data = registryService.getAdditionalChartsData();
        return Result.success(data);
    }
}

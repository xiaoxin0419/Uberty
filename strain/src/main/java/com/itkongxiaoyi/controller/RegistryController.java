package com.itkongxiaoyi.controller;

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
        return Result.success(registryService.getTaxonomyData());
    }
}

package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.Dashboard;
import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.service.IDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    
    @Autowired
    private IDashboardService dashboardService;
    
    @GetMapping
    public Result getDashboardData() {
        Dashboard data = dashboardService.getDashboardData();
        return Result.success(data);
    }
}

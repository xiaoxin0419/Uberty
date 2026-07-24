package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.entity.Statistics;
import com.itkongxiaoyi.service.StatisticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    @GetMapping
    public Result getStatistics() {
        Statistics stats = statisticsService.getStatistics();
        return Result.success(stats);
    }
}
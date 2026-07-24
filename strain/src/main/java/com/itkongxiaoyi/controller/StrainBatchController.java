package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.ResultBatch;
import com.itkongxiaoyi.service.BacdiveIdService;
import com.itkongxiaoyi.service.HalodomService;
import com.itkongxiaoyi.service.MicrobialStrainProService;
import com.itkongxiaoyi.service.NcbiDataService;
import com.itkongxiaoyi.service.StrainBatchService;
import com.itkongxiaoyi.service.StrainInfoService;
import com.itkongxiaoyi.service.TextService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class StrainBatchController {
    @Autowired
    private StrainBatchService strainBatchService;

    @Autowired
    private BacdiveIdService bacdiveIdService;

    @Autowired
    private MicrobialStrainProService microbialStrainProService;

    @Autowired
    private HalodomService halodomService;

    @Autowired
    private TextService textService;

    @Autowired
    private StrainInfoService strainInfoService;

    @Autowired
    private NcbiDataService ncbiDataService;

    @PostMapping("/api/strain/imports")
    public ResultBatch importStrainInfo(@RequestParam("file") MultipartFile file) {
        int count = strainBatchService.importStudents(file);
        return ResultBatch.success("菌株信息导入成功", count);
    }

    @PostMapping("/api/strain/imports/bacdive")
    public ResultBatch importBacdiveIds(@RequestParam("file") MultipartFile file) {
        int count = bacdiveIdService.importBacdiveIds(file);
        return ResultBatch.success("bacdive_id导入成功", count);
    }

    @PostMapping("/api/strain/imports/ncbidata")
    public ResultBatch importNcbiData(@RequestParam("file") MultipartFile file) {
        int count = ncbiDataService.importNcbiData(file);
        return ResultBatch.success("NCBI数据导入成功", count);
    }

    @GetMapping("/api/strain/export/pro")
    public void exportStrainPro(HttpServletResponse response) {
        microbialStrainProService.exportExcel(response);
    }

    @PostMapping("/api/strain/imports/halodom")
    public ResultBatch importHalodom(@RequestParam("file") MultipartFile file) {
        int count = halodomService.importSpecies(file);
        return ResultBatch.success("halodom物种导入成功", count);
    }

    @GetMapping("/api/strain/export/halodom")
    public void exportHalodom(HttpServletResponse response,
                              @RequestParam(defaultValue = "all") String type) {
        halodomService.exportExcel(response, type);
    }

    @GetMapping("/api/strain/export/text")
    public void exportText(HttpServletResponse response) {
        textService.exportExcel(response);
    }

    @PostMapping("/api/strain/imports/straininfo")
    public ResultBatch importStrainDesignation(@RequestParam("file") MultipartFile file) {
        int count = strainInfoService.importStrainInfo(file);
        return ResultBatch.success("菌株编号(Designation)导入成功", count);
    }

    @GetMapping("/api/strain/export/straininfo")
    public void exportStrainInfo(HttpServletResponse response,
                                 @RequestParam(defaultValue = "all") String type) {
        strainInfoService.exportExcel(response, type);
    }

}

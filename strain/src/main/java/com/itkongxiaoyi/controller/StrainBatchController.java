package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.ResultBatch;
import com.itkongxiaoyi.entity.StrainQueryParam;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.beans.propertyeditors.StringTrimmerEditor;
import com.itkongxiaoyi.service.MicrobialStrainProService;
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
    private MicrobialStrainProService microbialStrainProService;

    @InitBinder
    public void trimQueryStrings(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new StringTrimmerEditor(true));
    }

    @PostMapping("/api/strain/imports")
    public ResultBatch importStrains(@RequestParam("file") MultipartFile file) {
        int count = microbialStrainProService.importExcel(file);
        return ResultBatch.success("菌株信息导入成功", count);
    }

    @GetMapping("/api/strain/export")
    public void exportStrains(HttpServletResponse response, StrainQueryParam param) {
        microbialStrainProService.exportExcel(response, param);
    }
}

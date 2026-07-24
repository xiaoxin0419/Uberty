package com.itkongxiaoyi.service;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

public interface StrainInfoService {
    int importStrainInfo(MultipartFile file);

    void exportExcel(HttpServletResponse response, String type);
}

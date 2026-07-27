package com.itkongxiaoyi.service;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

public interface MicrobialStrainProService {
    int importExcel(MultipartFile file);
    void exportExcel(HttpServletResponse response);
}

package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.StrainQueryParam;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.multipart.MultipartFile;

public interface MicrobialStrainProService {
    int importExcel(MultipartFile file);
    void exportExcel(HttpServletResponse response, StrainQueryParam param);
}

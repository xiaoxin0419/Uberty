package com.itkongxiaoyi.service;

import org.springframework.web.multipart.MultipartFile;

public interface NcbiDataService {
    int importNcbiData(MultipartFile file);
}

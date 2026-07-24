package com.itkongxiaoyi.service;

import org.springframework.web.multipart.MultipartFile;

public interface StrainBatchService {
    int importStrains(MultipartFile file);
}

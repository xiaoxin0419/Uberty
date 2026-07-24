package com.itkongxiaoyi.service;

import org.springframework.web.multipart.MultipartFile;

public interface StrainBatchService {
    int importStudents(MultipartFile file);
}

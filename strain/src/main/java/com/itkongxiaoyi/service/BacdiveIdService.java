package com.itkongxiaoyi.service;

import org.springframework.web.multipart.MultipartFile;

public interface BacdiveIdService {
    int importBacdiveIds(MultipartFile file);
}

package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.Contact;
import com.itkongxiaoyi.mapper.ContactMapper;
import com.itkongxiaoyi.service.ContactService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ContactServiceImpl implements ContactService {

    @Autowired
    private ContactMapper contactMapper;

    @Override
    public Contact getEmail() {
        return contactMapper.getEmail();
    }
}
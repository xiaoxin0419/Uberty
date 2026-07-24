package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.Contact;
import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.service.ContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/contact")
public class ContactController {

    @Autowired
    private ContactService contactService;

    @GetMapping("/email")
    public Result getEmail() {
        Contact contact = contactService.getEmail();
        return Result.success(contact);
    }
}
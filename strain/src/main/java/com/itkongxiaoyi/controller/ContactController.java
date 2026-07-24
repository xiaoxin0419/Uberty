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

    /**
     * 获取联系邮箱信息
     *
     * @return 包含联系邮箱信息的统一响应结果，data 字段为 {@link Contact} 对象
     */
    @GetMapping("/email")
    public Result getEmail() {
        // 通过服务层查询联系邮箱信息
        Contact contact = contactService.getEmail();
        return Result.success(contact);
    }
}

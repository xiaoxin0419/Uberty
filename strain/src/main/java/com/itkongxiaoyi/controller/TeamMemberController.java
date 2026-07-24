package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.Result;
import com.itkongxiaoyi.entity.TeamMember;
import com.itkongxiaoyi.service.TeamMemberService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/team")
public class TeamMemberController {

    @Autowired
    private TeamMemberService teamMemberService;

    /**
     * 获取团队成员列表
     *
     * @return 包含团队成员列表的统一响应结果，data 字段为 {@link TeamMember} 列表
     */
    @GetMapping("/list")
    public Result list() {
        // 查询全部团队成员信息
        List<TeamMember> list = teamMemberService.list();
        return Result.success(list);
    }

    /**
     * 根据 ID 获取团队成员信息
     *
     * @param id 团队成员 ID
     * @return 包含团队成员信息的统一响应结果，data 字段为 {@link TeamMember} 对象
     */
    @GetMapping("/{id}")
    public Result getById(@PathVariable int id) {
        // 通过服务层根据 ID 查询团队成员
        TeamMember teamMember = teamMemberService.getById(id);
        return Result.success(teamMember);
    }
}

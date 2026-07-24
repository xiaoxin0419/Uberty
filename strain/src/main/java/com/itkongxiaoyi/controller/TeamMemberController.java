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

    @GetMapping("/list")
    public Result list() {
        List<TeamMember> list = teamMemberService.list();
        return Result.success(list);
    }

    @GetMapping("/{id}")
    public Result getById(@PathVariable int id) {
        TeamMember teamMember = teamMemberService.getById(id);
        return Result.success(teamMember);
    }
}

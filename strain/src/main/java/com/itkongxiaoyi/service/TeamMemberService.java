package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.TeamMember;

import java.util.List;

public interface TeamMemberService {
    List<TeamMember> list();

    TeamMember getById(int id);

    void add(TeamMember teamMember);

    void update(TeamMember teamMember);

    void delete(int id);
}
package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.TeamMember;
import com.itkongxiaoyi.mapper.TeamMemberMapper;
import com.itkongxiaoyi.service.TeamMemberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamMemberServiceImpl implements TeamMemberService {

    @Autowired
    private TeamMemberMapper teamMemberMapper;

    @Override
    public List<TeamMember> list() {
        return teamMemberMapper.list();
    }

    @Override
    public TeamMember getById(int id) {
        return teamMemberMapper.getById(id);
    }

    @Override
    public void add(TeamMember teamMember) {
        teamMemberMapper.add(teamMember);
    }

    @Override
    public void update(TeamMember teamMember) {
        teamMemberMapper.update(teamMember);
    }

    @Override
    public void delete(int id) {
        teamMemberMapper.delete(id);
    }
}
package com.itkongxiaoyi.mapper;

import com.itkongxiaoyi.entity.TeamMember;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface TeamMemberMapper {
    List<TeamMember> list();

    TeamMember getById(int id);

    void add(TeamMember teamMember);

    void update(TeamMember teamMember);

    void delete(int id);
}
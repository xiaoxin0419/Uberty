package com.itkongxiaoyi.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TeamMember {
    private int id;
    private String name;
    private String position;
    private String responsibility;
    private int isMain;
}
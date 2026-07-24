package com.itkongxiaoyi.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StrainInfo {
    /**
     * 菌株编号信息实体类
     */
    private Integer id;

    private String designation;

    private Integer isYes;
}

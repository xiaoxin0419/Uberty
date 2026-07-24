package com.itkongxiaoyi.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Strain {
    /**
     * 菌株信息实体类
     */
    private int id;//主键id

    private String StrainId; // 菌株编号

    private String strainName; // 菌株名称

    private String strainNumber; //权威菌株编号

    private String DetailedLink; //原始链接

    private int TypeStrain;//是否为模范菌株  1:是, 0:否


}


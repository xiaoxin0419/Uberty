package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class CountryData {
    private String name;
    private String code;
    private int value;
    
    public CountryData(String name, String code, int value) {
        this.name = name;
        this.code = code;
        this.value = value;
    }
}

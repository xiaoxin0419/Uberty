package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class TaxonomyItem {
    private String name;
    private int value;
    
    public TaxonomyItem(String name, int value) {
        this.name = name;
        this.value = value;
    }
}

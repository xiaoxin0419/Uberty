package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class CategoryItem {
    private String type;
    private int count;
    
    public CategoryItem(String type, int count) {
        this.type = type;
        this.count = count;
    }
}

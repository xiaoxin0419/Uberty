package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class HistogramItem {
    private double value;
    private int count;
    
    public HistogramItem(double value, int count) {
        this.value = value;
        this.count = count;
    }
}

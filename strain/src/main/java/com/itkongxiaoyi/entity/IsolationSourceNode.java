package com.itkongxiaoyi.entity;

import lombok.Data;
import java.util.List;

@Data
public class IsolationSourceNode {
    private String name;
    private int value;
    private List<IsolationSourceNode> children;
    
    public IsolationSourceNode(String name, int value) {
        this.name = name;
        this.value = value;
    }
}

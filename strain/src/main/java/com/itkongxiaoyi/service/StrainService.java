package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.StrainQueryParam;

import java.util.List;

public interface StrainService {

    /**
     * 分页查询
     */
    PageBean page(StrainQueryParam param);

    /**
     * 供前端三级联动下拉框使用的去重 isolation_source 候选值。
     *
     * @param levels 1/2/3 中需要返回的层级（可多个）
     * @param level1 上级（level1）的值，当查询 level2/level3 时用于过滤
     * @param level2 上级（level2）的值，当查询 level3 时用于过滤
     * @param keyword 模糊搜索关键词（可选）
     */
    List<String> suggestIsolationSources(List<Integer> levels,
                                         String level1,
                                         String level2,
                                         String keyword);

}

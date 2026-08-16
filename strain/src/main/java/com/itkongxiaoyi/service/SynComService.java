package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.CropTolerance;
import com.itkongxiaoyi.entity.SoilProperty;
import com.itkongxiaoyi.entity.SynComRequest;
import com.itkongxiaoyi.entity.SynComResult;

import java.util.List;
import java.util.Map;

/**
 * SynCom（合成微生物菌群）推荐服务。
 * 输入：隔离源（三级 isolation_source_level_1/2/3）+ 可选土壤 pH/盐度；
 * 流程：
 *   1. 模式判定：用户输入盐度 → SOIL_CROP（pH + 盐度参与硬筛选与环境评分，环境权重 40%）
 *               未输入盐度 → ISOLATION_ONLY（仅 pH 参与环境评分，环境权重 30%）
 *   2. 隔离源过滤：isolation_source_level_1/2/3 完全匹配 → 候选菌范围锁定
 *   3. 环境硬性筛选 + 单株环境+PGPR 综合评分取 Top20 候选池
 *   4. 遗传算法寻优（P=80、pC=0.8、pM=0.1、σ=16，最多 100 代，三收敛准则）
 *   5. 适应度最高的 5 株菌组合（适应度 = 成员单株分均值×0.4 + 两两互作均值×0.6）。
 */
public interface SynComService {

    /**
     * 执行 SynCom 推荐。
     *
     * @param request 隔离源三级 + 可选 ph / salinity
     * @return 完整推荐结果
     */
    SynComResult recommend(SynComRequest request);

    /**
     * 返回隔离源联动字典：任意已选级别会过滤其余两个级别的可选项。
     * level_1 受 level_2/level_3 过滤，level_2 受 level_1/level_3 过滤，level_3 受 level_1/level_2 过滤。
     * 用于前端渲染三级可任意顺序选择、联动刷新的下拉选项。
     */
    Map<String, Object> isolationSources(String level1, String level2, String level3);

    /**
     * 返回省份列表（来自 soil_properties_info.province 去重）。
     */
    List<String> provinces();

    /**
     * 根据省份模糊查询城市列表（soil_properties_info.city 去重）。
     */
    List<String> citiesByProvince(String province);

    /**
     * 根据省份+城市查询土壤类型及默认 pH 区间。
     */
    List<SoilProperty> soilTypes(String province, String city);

    /**
     * 返回作物列表（crop_tolerance_info 去重，含耐盐阈值）。
     */
    List<CropTolerance> crops();
}

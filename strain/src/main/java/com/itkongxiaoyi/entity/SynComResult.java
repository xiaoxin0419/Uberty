package com.itkongxiaoyi.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * SynCom 推荐结果。
 * 包含：输入参数解析、菌株综合排名、遗传算法进化信息、最终推荐组合、两两互作网络、雷达图汇总。
 */
@Data
public class SynComResult {

    /** 判定出的输入模式：ISOLATION_ONLY（仅 pH 参与环境评分）/ SOIL_CROP（pH+盐度参与环境评分） */
    private String mode;

    // ---- 隔离源（菌群来源维度） ----
    private String isolationSourceLevel1;
    private String isolationSourceLevel2;
    private String isolationSourceLevel3;
    /** 隔离源过滤命中的菌株数（未做环境筛选之前） */
    private int isolationStrains;

    // ---- 环境参数（用户输入优先；不输入时仅用 pH/盐度评分兜底） ----
    private BigDecimal effectivePh;
    private BigDecimal effectiveSalinity;
    /** 用户是否输入了 pH / 盐度 */
    private boolean userPh;
    private boolean userSalinity;

    // ---- 统计信息 ----
    private int totalStrains;
    private int filteredStrains;
    private int candidateSize;
    /** 遗传算法累计评估的菌群组合数（种群大小 × 实际迭代代数） */
    private long combinationsEvaluated;

    // ---- 遗传算法运行信息 ----
    /** 种群大小 P（每代评估的组合数） */
    private int populationSize;
    /** 交叉概率 pC */
    private double crossoverRate;
    /** 变异概率 pM */
    private double mutationRate;
    /** 父代保留数 σ */
    private int parentCount;
    /** 实际执行的迭代代数 */
    private int generations;
    /** 最大迭代代数 */
    private int maxGenerations;
    /** 是否满足全部三个收敛准则 */
    private boolean converged;
    /** 实际满足的收敛准则描述列表 */
    private List<String> convergenceCriteria;
    /** 每代最佳适应度（进化曲线） */
    private List<Double> bestFitnessHistory;
    /** 每代平均适应度（进化曲线） */
    private List<Double> avgFitnessHistory;

    // ---- 菌株综合排名（隔离源+环境筛选后，按最终综合得分降序） ----
    private List<RankedStrain> ranking;

    // ---- 最终推荐 SynCom ----
    private SynCom syncom;

    /** 最终组合的适应度分解 */
    private FitnessBreakdown fitnessBreakdown;

    // ---- 雷达图：五项 PGPR 评分汇总（每项满分 100 = 5 株 × 20 分） ----
    private Map<String, Integer> radar;

    /** 单株菌评分结果 */
    @Data
    public static class RankedStrain {
        private Integer id;
        private String number;
        private String scientificName;
        private String genus;
        private String species;
        private BigDecimal phOptimumMin;
        private BigDecimal phOptimumMax;
        private BigDecimal saltOptimumMin;
        private BigDecimal saltOptimumMax;
        /** 隔离源（用于详情展示） */
        private String isolationSourceLevel1;
        private String isolationSourceLevel2;
        private String isolationSourceLevel3;
        /** 环境适配度得分（0-100） */
        private BigDecimal envScore;
        /** PGPR 得分（0-100） */
        private BigDecimal pgprScore;
        /** 最终综合得分（0-100） */
        private BigDecimal totalScore;
        /** 五项 PGPR 分项：nitrogenFixation / phosphateSolubilization / iaa / eps / acc */
        private Map<String, Integer> pgprDetail;
    }

    /** 推荐组合 */
    @Data
    public static class SynCom {
        /** 组合互作评分（所有两两组合得分的平均，0-100） */
        private BigDecimal score;
        /** 组合适应度（综合单株评分与互作评分，0-100） */
        private BigDecimal fitness;
        private List<Member> members;
        /** 组合内全部两两互作（5 株 → 10 对） */
        private List<Pair> pairwise;
    }

    /** 组合成员 */
    @Data
    public static class Member {
        private Integer id;
        private String number;
        private String scientificName;
        private String genus;
        private String species;
        private BigDecimal totalScore;
        private String isolationSourceLevel1;
        private String isolationSourceLevel2;
        private String isolationSourceLevel3;
        private Map<String, Integer> pgprDetail;
    }

    /** 两株菌互作 */
    @Data
    public static class Pair {
        private Integer strainAId;
        private String strainANumber;
        private String strainAName;
        private Integer strainBId;
        private String strainBNumber;
        private String strainBName;
        /** 环境适配度（0-40） */
        private Integer envScore;
        /** 功能互补度（0-40） */
        private Integer complementScore;
        /** 功能冗余性（0-20，得分越高冗余越低） */
        private Integer redundancyScore;
        /** 互作综合得分（0-100） */
        private Integer total;
        /** 互作关系：Synergism / Commensalism / Neutralism / Competition / Antagonism */
        private String relation;
    }

    /** 最终组合的适应度分解 */
    @Data
    public static class FitnessBreakdown {
        /** 成员单株综合评分均值（0-100） */
        private BigDecimal memberScore;
        /** 两两互作评分均值（0-100） */
        private BigDecimal pairScore;
        /** 互作中环境适配均值（0-40） */
        private BigDecimal envScore;
        /** 互作中功能互补均值（0-40） */
        private BigDecimal complementScore;
        /** 互作中功能冗余均值（0-20，越高冗余越低） */
        private BigDecimal redundancyScore;
        /** 最终适应度（0-100） */
        private BigDecimal total;
    }
}

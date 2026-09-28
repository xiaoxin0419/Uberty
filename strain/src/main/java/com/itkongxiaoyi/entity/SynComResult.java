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

    /** Input mode: SOIL_CROP (pH and salinity scoring). */
    private String mode;

    // Target pH (explicit or regional) and required salinity (% w/v).
    private BigDecimal effectivePh;
    private BigDecimal effectiveSalinity;
    /** 用户是否输入了 pH / 盐度 */
    private boolean userPh;
    private boolean userSalinity;

    // ---- 统计信息 ----
    /** Number of modeled strains before environment filtering. */
    private int totalStrains;
    private int filteredStrains;
    private int candidateSize;
    /** EWM weights, calculated over all eligible modeled strains. */
    private Map<String, Double> environmentWeights;
    private String optimizationStatus;
    private String optimizationMessage;
    private long randomSeed;
    private int optimizationCandidateSize;
    private long possibleCombinations;
    private List<Integer> excludedPgprIds;
    /** Bit positions in each solution encoding, in order. */
    private List<Integer> optimizationCandidateIds;
    private List<String> inactivePgprMetrics;
    private List<ParetoSolution> paretoSolutions;
    /** Full final survivor cohort for metabolic reranking, not just Front 1. */
    @com.fasterxml.jackson.annotation.JsonIgnore
    private List<ParetoSolution> finalistSolutions;
    private MetabolicRankingResult metabolicRanking;
    /** Unique communities evaluated (cached by member set). */
    private long combinationsEvaluated;

    // ---- 遗传算法运行信息 ----
    /** 种群大小 P（每代评估的组合数） */
    private int populationSize;
    /** 交叉概率 pC */
    private double crossoverRate;
    /** 变异概率 pM */
    private double mutationRate;
    /** 实际执行的迭代代数 */
    private int generations;
    /** 最大迭代代数 */
    private int maxGenerations;

    // Ranked strains after environment filtering.
    private List<RankedStrain> ranking;

    // ---- 最终推荐 SynCom ----
    private SynCom syncom;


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
        private double phMembership;
        private double salinityMembership;
        /** TOPSIS relative closeness (0-1); ranking uses full precision. */
        private double closeness;
        /** PGPR 得分（0-100） */
        private BigDecimal pgprScore;
        /** TOPSIS closeness × 100, retained for display compatibility only. */
        private BigDecimal totalScore;
        /** 五项 PGPR 分项：nitrogenFixation / phosphateSolubilization / iaa / eps / acc */
        private Map<String, Integer> pgprDetail;
        private Map<String, BigDecimal> pgprRaw;
    }

    /** 推荐组合 */
    @Data
    public static class SynCom {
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
        private double closeness;
        private Map<String, BigDecimal> pgprRaw;
        private Map<String, Double> pgprNormalized;
    }

    /** 两株菌互作 */
    @Data
    public static class Pair {
        private double brayCurtis;
        private double jaccardDistance;
        private Integer strainAId;
        private String strainANumber;
        private String strainAName;
        private Integer strainBId;
        private String strainBNumber;
        private String strainBName;
    }

    @Data
    public static class ParetoSolution {
        private String key;
        private String encoding;
        private double f1;
        private double f2;
        private double f3;
        private List<Member> members;
        private List<Pair> pairwise;
        private Map<String, Double> meanFunctions;
    }

}

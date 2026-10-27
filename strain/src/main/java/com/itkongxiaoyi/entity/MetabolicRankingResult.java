package com.itkongxiaoyi.entity;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

/** 第三阶段返回结构：名次越小越好，积分越大越好，二者不可混用。 */
@Data
public class MetabolicRankingResult {
    private String status;
    private String message;
    /** 第二阶段提交的存活群落数，不是全部曾评估的组合数。 */
    private int submittedCount;
    /** 两个排名共用样本量N，包含允许缺失补零的群落。 */
    private int rankedCount;
    private double mipColorMax = 1;
    private String source = "strain_pair_metabolic_scores (joined by strain number)";
    private List<ExcludedCommunity> excluded = new ArrayList<>();
    private List<Community> topCommunities = new ArrayList<>();

    @Data
    public static class ExcludedCommunity {
        private String key;
        private List<String> reasons = new ArrayList<>();
    }

    @Data
    public static class Community {
        private SynComResult.ParetoSolution solution;
        private int geneticFront;
        private double geneticRank;
        private double mipRank;
        /** MRO参考名次，不参与代谢或综合评分。 */
        private double mroRank;
        /** 代谢分数等于MIP总和，降序确定代谢名次，不是最终综合分。 */
        private double metabolicScore;
        /** 代谢模型排名，平均并列名次可能为小数。 */
        private double metabolicRank;
        private double geneticRankPoints;
        private double metabolicRankPoints;
        /** 最终排序依据：(N+1-GA名次)+(N+1-代谢名次)，降序。 */
        private double combinedScore;
        private int finalRank;
        private double mipSum;
        private double mroSum;
        private int edgeCount;
        /** 至少一项评分缺失的菌对数（0到10），不是缺失单元格数。 */
        private int missingPairCount;
        private double density;
        private double averageStrength;
        /** Same taxonomy-sorted order for both matrix axes. Null diagonal. */
        private List<Node> nodes = new ArrayList<>();
        private List<Pair> pairs = new ArrayList<>();
        /** 非对角null是缺失，数值0是实测零，对角null是不评分；行列均对应nodes。 */
        private Double[][] mipMatrix;
        private Double[][] mroMatrix;
    }

    @Data
    public static class Node {
        private Integer id;
        private String number;
        private String scientificName;
        private String genus;
        private double strength;
    }

    @Data
    public static class Pair {
        // Strings preserve BIGINT number keys in browsers without precision loss.
        private String numberA;
        private String numberB;
        private boolean mipMissing;
        private boolean mroMissing;
        private double mip;
        private double mro;
    }
}

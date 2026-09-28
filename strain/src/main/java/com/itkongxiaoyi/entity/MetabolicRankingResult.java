package com.itkongxiaoyi.entity;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class MetabolicRankingResult {
    private String status;
    private String message;
    private int submittedCount;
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
        private double mroRank;
        private double metabolicScore;
        private double metabolicRank;
        private double geneticRankPoints;
        private double metabolicRankPoints;
        private double combinedScore;
        private double finalRank;
        private double mipSum;
        private double mroSum;
        private int edgeCount;
        private int missingPairCount;
        private double density;
        private double averageStrength;
        /** Same taxonomy-sorted order for both matrix axes. Null diagonal. */
        private List<Node> nodes = new ArrayList<>();
        private List<Pair> pairs = new ArrayList<>();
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

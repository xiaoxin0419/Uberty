package com.itkongxiaoyi.service.impl;

import java.math.BigDecimal;

/**
 * 第一阶段算法：高斯隶属度 → 向量归一化 → 熵权 EWM → TOPSIS 贴近度 Ci。
 * 调用方 SynComServiceImpl 负责 ismodel/环境范围筛选、组装两列矩阵和截取 Top20。
 * 本类仅计算，不查询数据库；两列固定为 pH、盐度（输入与数据库统一为 % w/v）。
 */
final class EnvironmentTopsis {
    private EnvironmentTopsis() {}

    /** 1.1 校验完整范围：生长区间必须有宽度，最适区间有序且位于生长区间内。 */
    static boolean validRange(BigDecimal optimumMin, BigDecimal optimumMax,
                              BigDecimal growthMin, BigDecimal growthMax) {
        return optimumMin != null && optimumMax != null && growthMin != null && growthMax != null
                && growthMin.compareTo(growthMax) < 0
                && optimumMin.compareTo(optimumMax) <= 0
                && optimumMin.compareTo(growthMin) >= 0 && optimumMax.compareTo(growthMax) <= 0;
    }

    /** 1.2 最适 min/max 取中点 c；σ=生长区间宽度/6，μ=exp(-(x-c)²/(2σ²))。 */
    static double membership(BigDecimal target, BigDecimal optimumMin, BigDecimal optimumMax,
                             BigDecimal growthMin, BigDecimal growthMax) {
        double center = optimumMin.add(optimumMax).doubleValue() / 2;
        // The full growth interval spans six standard deviations. This also defines
        // the bandwidth consistently when the optimum is not the interval midpoint.
        double sigma = growthMax.subtract(growthMin).doubleValue() / 6;
        double distance = (target.doubleValue() - center) / sigma;
        return Math.exp(-0.5 * distance * distance);
    }

    /** weights 按 pH/盐度排列；closeness 与输入矩阵的菌株行顺序一致。 */
    record Result(double[] weights, double[] closeness) {}

    /** 1.3 在整个环境合格池上计算权重和 Ci，然后调用方排序，而非先截取再赋权。 */
    static Result evaluate(double[][] x) {
        int m = x.length;
        int n = 2;
        double[][] z = new double[m][n];
        double[] weights = new double[n];
        double weightSum = 0;
        // 1.3.1 按列做 L2 归一化，再计算 p、信息熵 e 和差异系数 d=1-e；约定 0ln0=0。
        for (int j = 0; j < n; j++) {
            double norm = 0;
            for (double[] row : x) norm = Math.hypot(norm, row[j]);
            double sum = 0;
            for (int i = 0; i < m; i++) {
                z[i][j] = norm == 0 ? 0 : x[i][j] / norm;
                sum += z[i][j];
            }
            double entropy = 0;
            if (m > 1 && sum > 0) {
                for (int i = 0; i < m; i++) {
                    double p = z[i][j] / sum;
                    if (p > 0) entropy -= p * Math.log(p) / Math.log(m);
                }
                weights[j] = Math.max(0, 1 - entropy);
                if (weights[j] < 1e-12) weights[j] = 0;
            }
            weightSum += weights[j];
        }
        // 1.3.2 w=d/Σd；所有指标都无区分度时退回等权。
        for (int j = 0; j < n; j++) weights[j] = weightSum == 0 ? 1.0 / n : weights[j] / weightSum;

        // 1.3.3 两项隶属度均为效益型：加权后逐列最大/最小为正/负理想解。
        double[] best = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        double[] worst = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                z[i][j] *= weights[j];
                best[j] = Math.max(best[j], z[i][j]);
                worst[j] = Math.min(worst[j], z[i][j]);
            }
        }
        // 1.3.4 欧氏距离得到 Ci=D-/(D++D-)；理想解重合时以 0.5 表示并列。
        double[] closeness = new double[m];
        for (int i = 0; i < m; i++) {
            double positive = Math.hypot(z[i][0] - best[0], z[i][1] - best[1]);
            double negative = Math.hypot(z[i][0] - worst[0], z[i][1] - worst[1]);
            // Coincident ideals (including a single strain) are an undifferentiated tie.
            closeness[i] = positive + negative == 0 ? 0.5 : negative / (positive + negative);
        }
        return new Result(weights, closeness);
    }
}

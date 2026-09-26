package com.itkongxiaoyi.service.impl;

import java.math.BigDecimal;

/** Gaussian memberships followed by vector normalization, EWM and TOPSIS. */
final class EnvironmentTopsis {
    private EnvironmentTopsis() {}

    static boolean validRange(BigDecimal optimumMin, BigDecimal optimumMax,
                              BigDecimal growthMin, BigDecimal growthMax) {
        return optimumMin != null && optimumMax != null && growthMin != null && growthMax != null
                && growthMin.compareTo(growthMax) < 0
                && optimumMin.compareTo(optimumMax) <= 0
                && optimumMin.compareTo(growthMin) >= 0 && optimumMax.compareTo(growthMax) <= 0;
    }

    static double membership(BigDecimal target, BigDecimal optimumMin, BigDecimal optimumMax,
                             BigDecimal growthMin, BigDecimal growthMax) {
        double center = optimumMin.add(optimumMax).doubleValue() / 2;
        // The full growth interval spans six standard deviations. This also defines
        // the bandwidth consistently when the optimum is not the interval midpoint.
        double sigma = growthMax.subtract(growthMin).doubleValue() / 6;
        double distance = (target.doubleValue() - center) / sigma;
        return Math.exp(-0.5 * distance * distance);
    }

    record Result(double[] weights, double[] closeness) {}

    static Result evaluate(double[][] x) {
        int m = x.length;
        int n = 2;
        double[][] z = new double[m][n];
        double[] weights = new double[n];
        double weightSum = 0;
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
        for (int j = 0; j < n; j++) weights[j] = weightSum == 0 ? 1.0 / n : weights[j] / weightSum;

        double[] best = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        double[] worst = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                z[i][j] *= weights[j];
                best[j] = Math.max(best[j], z[i][j]);
                worst[j] = Math.min(worst[j], z[i][j]);
            }
        }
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

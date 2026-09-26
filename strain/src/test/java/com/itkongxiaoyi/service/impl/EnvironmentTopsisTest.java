package com.itkongxiaoyi.service.impl;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class EnvironmentTopsisTest {
    private BigDecimal bd(double value) { return BigDecimal.valueOf(value); }

    @Test
    void reproducesFourStrainExampleWithoutIntermediateRounding() {
        double[][] ph = {{8.5, 7, 10}, {8, 7, 9}, {9, 7.5, 10.5}, {8.3, 7.5, 9.1}};
        // Convert every salinity from g/L to % w/v, including the target.
        double[][] salt = {{1, .4, 1.6}, {.8, .2, 1.4}, {1.2, .6, 1.8}, {.6, 0, 1.2}};
        double[][] x = new double[4][2];
        for (int i = 0; i < 4; i++) {
            x[i][0] = EnvironmentTopsis.membership(bd(8.5), bd(ph[i][0]), bd(ph[i][0]), bd(ph[i][1]), bd(ph[i][2]));
            x[i][1] = EnvironmentTopsis.membership(bd(1), bd(salt[i][0]), bd(salt[i][0]), bd(salt[i][1]), bd(salt[i][2]));
        }
        assertArrayEquals(new double[]{1, 1}, x[0], 1e-12);
        assertEquals(.3246524674, x[1][0], 1e-9);
        assertEquals(.1353352832, x[3][1], 1e-9);
        var result = EnvironmentTopsis.evaluate(x);
        assertArrayEquals(new double[]{.3065873171, .6934126829}, result.weights(), 1e-9);
        assertArrayEquals(new double[]{1, .4948476412, .5329165511, .1683733932}, result.closeness(), 1e-9);
    }

    @Test
    void usesOptimumMidpointAndFullGrowthWidthForAsymmetricRange() {
        assertEquals(1, EnvironmentTopsis.membership(bd(8.5), bd(8), bd(9), bd(7), bd(11)), 1e-12);
        assertEquals(Math.exp(-1.125), EnvironmentTopsis.membership(bd(9.5), bd(8), bd(9), bd(7), bd(11)), 1e-12);
        assertFalse(EnvironmentTopsis.validRange(bd(8), bd(9), bd(7), bd(7)));
        assertFalse(EnvironmentTopsis.validRange(null, bd(9), bd(7), bd(10)));
        assertFalse(EnvironmentTopsis.validRange(bd(9), bd(8), bd(7), bd(10)));
        assertFalse(EnvironmentTopsis.validRange(bd(6), bd(8), bd(7), bd(10)));
    }

    @Test
    void handlesSingleCandidateTiesAndZeroColumns() {
        var single = EnvironmentTopsis.evaluate(new double[][]{{.4, .8}});
        assertArrayEquals(new double[]{.5, .5}, single.weights());
        assertArrayEquals(new double[]{.5}, single.closeness());
        var ties = EnvironmentTopsis.evaluate(new double[][]{{.4, .8}, {.4, .8}});
        assertArrayEquals(new double[]{.5, .5}, ties.closeness());
        var zero = EnvironmentTopsis.evaluate(new double[][]{{0, 1}, {0, .1}});
        assertArrayEquals(new double[]{0, 1}, zero.weights());
        assertArrayEquals(new double[]{1, 0}, zero.closeness());
        var allZero = EnvironmentTopsis.evaluate(new double[][]{{0, 0}, {0, 0}});
        assertArrayEquals(new double[]{.5, .5}, allZero.closeness());
    }
}

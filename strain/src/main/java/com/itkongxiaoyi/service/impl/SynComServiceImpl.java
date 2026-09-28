package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.CropTolerance;
import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.SoilProperty;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.entity.SynComRequest;
import com.itkongxiaoyi.entity.SynComResult;
import com.itkongxiaoyi.mapper.SynComMetaMapper;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.SynComService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 群落推荐总入口：负责数据库筛选、输入/输出组装和三个阶段的串联。
 * 第一阶段 EnvironmentTopsis：环境适应性 Ci → 单菌 Top20。
 * 第二阶段 SynComNsga2：五株群落优化 → 最终存活群落（最多80个）。
 * 第三阶段 MetabolicRankingService：读取已有 MIP/MRO → 双排名融合 → 综合 Top20。
 * 算法分别放在上述三个类中；本类不实现遗传算子或代谢模型重建。
 */
@Service
public class SynComServiceImpl implements SynComService {

    private static final int CANDIDATE_SIZE = 20;

    private static final String KEY_NF = "nitrogenFixation";
    private static final String KEY_PS = "phosphateSolubilization";
    private static final String KEY_IAA = "iaa";
    private static final String KEY_EPS = "eps";
    private static final String KEY_ACC = "acc";
    private static final String[] PGPR_KEYS = {KEY_NF, KEY_PS, KEY_IAA, KEY_EPS, KEY_ACC};


    @Autowired
    private StrainMapper strainMapper;

    @Autowired
    private SynComMetaMapper synComMetaMapper;
    @Autowired
    private MetabolicRankingService metabolicRankingService;

    @Override
    public List<String> provinces() {
        return synComMetaMapper.findDistinctProvinces();
    }

    @Override
    public List<String> citiesByProvince(String province) {
        if (blankToNull(province) == null) {
            return Collections.emptyList();
        }
        return synComMetaMapper.findCitiesByProvince(province.trim());
    }

    @Override
    public List<SoilProperty> soilTypes(String province, String city) {
        if (blankToNull(province) == null || blankToNull(city) == null) {
            return Collections.emptyList();
        }
        return synComMetaMapper.findSoilTypes(province.trim(), city.trim());
    }

    @Override
    public List<CropTolerance> crops() {
        return synComMetaMapper.findCrops();
    }

    private static String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
    private BigDecimal resolveRegionPh(SynComRequest request) {
        String province = blankToNull(request.getProvince());
        String city = blankToNull(request.getCity());
        String soilType = blankToNull(request.getSoilType());
        if (province == null || city == null) {
            return null;
        }
        List<SoilProperty> soils = synComMetaMapper.findSoilTypes(province, city);
        for (SoilProperty s : soils) {
            if (soilType != null && !soilType.equals(s.getSoilTypeName())) {
                continue;
            }
            if (s.getPhMin() != null && s.getPhMax() != null) {
                return s.getPhMin().add(s.getPhMax())
                        .divide(BigDecimal.valueOf(2), 1, RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    @Override
    public SynComResult recommend(SynComRequest request) {
        // 【输入准备】用户 pH 优先，否则使用地区土壤区间中点；盐度必须按 % w/v 输入。
        BigDecimal regionPh = resolveRegionPh(request);
        boolean userPh = request.getPh() != null;
        boolean userSalinity = request.getSalinity() != null;

        BigDecimal ph = userPh ? request.getPh() : regionPh;
        BigDecimal salinity = userSalinity ? request.getSalinity() : null;

        // Crop conductivity thresholds (dS/m) cannot supply concentration (% w/v).
        if (salinity == null) {
            throw new IllegalArgumentException("Soil salinity in % (w/v) is required");
        }
        if (ph == null) {
            throw new IllegalArgumentException("Soil pH is required for Gaussian EWM-TOPSIS ranking");
        }
        if (ph.signum() < 0 || ph.compareTo(new BigDecimal("14")) > 0 || salinity.signum() < 0) {
            throw new IllegalArgumentException("pH must be between 0 and 14 and salinity must be nonnegative");
        }

        SynComResult result = new SynComResult();
        result.setMode("SOIL_CROP");
        result.setEffectivePh(ph);
        result.setEffectiveSalinity(salinity);
        result.setUserPh(userPh);
        result.setUserSalinity(userSalinity);

        // 【阶段1 / 1.1 候选资格】只读 ismodel=1；随后校验目标落在生长范围及范围数据完整性。
        StrainQueryParam query = new StrainQueryParam();
        query.setIsmodel(1);
        List<MicrobialStrainPro> strains = strainMapper.list(query);
        if (strains == null) strains = Collections.emptyList();

        List<MicrobialStrainPro> pool = new ArrayList<>();
        for (MicrobialStrainPro s : strains) {
            if (!Integer.valueOf(1).equals(s.getIsmodel())) continue;
            if (!inRange(ph, s.getPhGrowthMin(), s.getPhGrowthMax())) continue;
            if (!inRange(salinity, s.getSaltGrowthMin(), s.getSaltGrowthMax())) continue;
            if (!EnvironmentTopsis.validRange(s.getPhOptimumMin(), s.getPhOptimumMax(),
                    s.getPhGrowthMin(), s.getPhGrowthMax())) continue;
            if (!EnvironmentTopsis.validRange(s.getSaltOptimumMin(), s.getSaltOptimumMax(),
                    s.getSaltGrowthMin(), s.getSaltGrowthMax())) continue;
            pool.add(s);
        }
        result.setTotalStrains((int) strains.stream().filter(s -> Integer.valueOf(1).equals(s.getIsmodel())).count());
        result.setEnvironmentWeights(Collections.emptyMap());
        result.setFilteredStrains(pool.size());

        // 空池也经过后两阶段的空输入分支，统一返回状态，避免前端收到不完整结构。
        if (pool.isEmpty()) {
            result.setRanking(Collections.emptyList());
            result.setCandidateSize(0);
            SynComNsga2.optimize(List.of(), request.getRandomSeed() == null ? 20260927L : request.getRandomSeed(), result);
            metabolicRankingService.attach(result);
            return result;
        }

        // 【阶段1 / 1.2 环境量化】每行一株菌，两列分别为 pH 与盐度高斯隶属度。
        double[][] memberships = new double[pool.size()][2];
        for (int i = 0; i < pool.size(); i++) {
            MicrobialStrainPro s = pool.get(i);
            memberships[i][0] = EnvironmentTopsis.membership(ph, s.getPhOptimumMin(),
                    s.getPhOptimumMax(), s.getPhGrowthMin(), s.getPhGrowthMax());
            memberships[i][1] = EnvironmentTopsis.membership(salinity, s.getSaltOptimumMin(),
                    s.getSaltOptimumMax(), s.getSaltGrowthMin(), s.getSaltGrowthMax());
        }
        // 【阶段1 / 1.3 单菌评分】全池熵权 + TOPSIS；Ci 越大环境适应性排序越靠前。
        EnvironmentTopsis.Result scores = EnvironmentTopsis.evaluate(memberships);
        result.setEnvironmentWeights(Map.of("ph", scores.weights()[0], "salinity", scores.weights()[1]));
        // PGPR remains available for community interactions and display, not Top20 ranking.
        Map<Integer, Map<String, Integer>> pgprDetails = pgprScores(pool);
        List<SynComResult.RankedStrain> ranking = new ArrayList<>();
        for (int i = 0; i < pool.size(); i++) {
            MicrobialStrainPro s = pool.get(i);
            SynComResult.RankedStrain r = new SynComResult.RankedStrain();
            r.setId(s.getId());
            r.setNumber(s.getNumber());
            r.setScientificName(s.getScientificName());
            r.setGenus(s.getGenus());
            r.setSpecies(s.getSpecies());
            r.setPhOptimumMin(s.getPhOptimumMin());
            r.setPhOptimumMax(s.getPhOptimumMax());
            r.setSaltOptimumMin(s.getSaltOptimumMin());
            r.setSaltOptimumMax(s.getSaltOptimumMax());
            r.setIsolationSourceLevel1(s.getIsolationSourceLevel1());
            r.setIsolationSourceLevel2(s.getIsolationSourceLevel2());
            r.setIsolationSourceLevel3(s.getIsolationSourceLevel3());
            r.setPhMembership(memberships[i][0]);
            r.setSalinityMembership(memberships[i][1]);
            r.setCloseness(scores.closeness()[i]);
            double env = scores.closeness()[i] * 100;
            int pgprSum = pgprDetails.get(s.getId()).values().stream().mapToInt(Integer::intValue).sum();
            double total = env;
            r.setEnvScore(round(env));
            r.setPgprScore(new BigDecimal(pgprSum));
            r.setTotalScore(round(total));
            r.setPgprDetail(pgprDetails.get(s.getId()));
            Map<String, BigDecimal> raw = new LinkedHashMap<>();
            getPgpGetters().forEach((key, getter) -> raw.put(key, getter.apply(s)));
            r.setPgprRaw(raw);
            ranking.add(r);
        }
        // 【阶段1 / 1.4 入围】Ci 降序、同分按主键稳定排列；截取最多20株，不按 PGPR 加权。
        ranking.sort(Comparator.comparingDouble(SynComResult.RankedStrain::getCloseness).reversed()
                .thenComparing(SynComResult.RankedStrain::getId));
        result.setRanking(ranking);

        int candidateN = Math.min(CANDIDATE_SIZE, ranking.size());
        result.setCandidateSize(candidateN);
        List<SynComResult.RankedStrain> candidates = ranking.subList(0, candidateN);

        // 【阶段2】仅在 Top20 内检查原始 PGPR，归一化并优化五株组合；不从第21名后补位。
        SynComNsga2.optimize(candidates, request.getRandomSeed() == null ? 20260927L : request.getRandomSeed(), result);
        // 【阶段3】同一批群落做 GA/代谢双排名，积分相加取综合 Top20，默认选综合第一名。
        metabolicRankingService.attach(result);
        return result;
    }

    // =====================================================================
    // 兼容展示字段：旧 PGPR 分档分数，不参与 Ci、F1/F2/F3 或第三阶段综合得分。
    // =====================================================================

    /** 仅生成旧接口展示分档；这里缺失值的5分占位不是实测值，阶段2另用 pgprRaw 校验。 */
    private Map<Integer, Map<String, Integer>> pgprScores(List<MicrobialStrainPro> pool) {
        Map<Integer, Map<String, Integer>> result = new HashMap<>();
        for (MicrobialStrainPro s : pool) {
            result.put(s.getId(), new HashMap<>());
        }
        Map<String, Function<MicrobialStrainPro, BigDecimal>> getters = getPgpGetters();
        for (String key : PGPR_KEYS) {
            List<BigDecimal> values = new ArrayList<>();
            for (MicrobialStrainPro s : pool) {
                BigDecimal v = getters.get(key).apply(s);
                if (v != null) values.add(v);
            }
            values.sort(Collections.reverseOrder());
            Map<BigDecimal, Integer> valueScore = new HashMap<>();
            int n = values.size();
            for (int i = 0; i < n; i++) {
                BigDecimal v = values.get(i);
                if (!valueScore.containsKey(v)) {
                    double percentile = (double) i / n * 100;
                    valueScore.put(v, percentileToScore(percentile));
                }
            }
            for (MicrobialStrainPro s : pool) {
                BigDecimal v = getters.get(key).apply(s);
                int pts = (v == null) ? 5 : valueScore.getOrDefault(v, 5);
                result.get(s.getId()).put(key, pts);
            }
        }
        return result;
    }

    private Map<String, Function<MicrobialStrainPro, BigDecimal>> getPgpGetters() {
        Map<String, Function<MicrobialStrainPro, BigDecimal>> m = new HashMap<>();
        m.put(KEY_NF, MicrobialStrainPro::getNitrogenFixation);
        m.put(KEY_PS, MicrobialStrainPro::getPhosphateSolubilization);
        m.put(KEY_IAA, MicrobialStrainPro::getIaaProduction);
        m.put(KEY_EPS, MicrobialStrainPro::getEpsProduction);
        m.put(KEY_ACC, MicrobialStrainPro::getAccDeaminase);
        return m;
    }

    private int percentileToScore(double percentile) {
        if (percentile < 25) return 20;
        if (percentile < 50) return 15;
        if (percentile < 75) return 10;
        return 5;
    }

    // =====================================================================
    // 通用辅助：闭区间判断和兼容展示值舍入（遗传算法见 SynComNsga2）。
    // =====================================================================

    private boolean inRange(BigDecimal value, BigDecimal min, BigDecimal max) {
        return value != null && min != null && max != null
                && value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }

    private BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
    }
}

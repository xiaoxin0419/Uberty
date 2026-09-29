<script>
export default { name: "StatisticsPage" };
</script>

<script setup>
import { computed, onMounted, ref, watch } from "vue";
import { getTaxonomyApi } from "@/api/registry";
import { getEnvironmentCatalogApi } from "@/api/statistics";
import TaxonomyDashboard from "./components/TaxonomyDashboard.vue";
import StatisticsChart from "./components/StatisticsChart.vue";
import {
  groupCounts,
  validRange,
  phDistribution,
  barOptions,
  donutOptions,
  filterRecords,
  isTaxonomyData,
  isEnvironmentCatalog,
} from "./statisticsData.mjs";

const active = ref("strains");
const taxonomy = ref({}),
  catalog = ref({ crops: [], soils: [] });
const taxonomyLoading = ref(false),
  environmentLoading = ref(false);
const taxonomyError = ref(""),
  environmentError = ref("");
const keyword = ref(""),
  province = ref(""),
  page = ref(1);
const crops = computed(() => catalog.value.crops || []);
const soils = computed(() => catalog.value.soils || []);
const provinceItems = computed(() => groupCounts(soils.value, "province"));
const validCropCount = computed(
  () =>
    crops.value.filter((c) =>
      validRange(c.salinityThresholdMin, c.salinityThresholdMax)
    ).length
);
const validSoilCount = computed(
  () => soils.value.filter((s) => validRange(s.phMin, s.phMax, 14)).length
);
const filtered = computed(() => {
  const source = active.value === "crops" ? crops.value : soils.value;
  const keys =
    active.value === "crops"
      ? [
          "cropName",
          "scientificName",
          "cropType",
          "usagePurpose",
          "saltTolerance",
          "droughtHeatTol",
        ]
      : ["province", "city", "soilTypeName", "landUse"];
  return filterRecords(
    source,
    keys,
    keyword.value,
    active.value === "soils" ? province.value : ""
  );
});
const visibleRows = computed(() =>
  filtered.value.slice((page.value - 1) * 10, page.value * 10)
);
watch([active, keyword, province], () => {
  page.value = 1;
});
watch(active, () => {
  keyword.value = "";
  province.value = "";
});
watch(
  () => filtered.value.length,
  (total) => {
    page.value = Math.min(page.value, Math.max(1, Math.ceil(total / 10)));
  }
);
const fmt = (value) => (value == null ? "--" : Number(value).toLocaleString());
const rangeText = (raw, min, max, ceiling = Infinity) => {
  if (raw != null && String(raw).trim() && String(raw).trim() !== "--")
    return raw;
  const range = validRange(min, max, ceiling);
  return range
    ? range[0] === range[1]
      ? String(range[0])
      : `${range[0]} - ${range[1]}`
    : "Not recorded";
};
async function loadTaxonomy() {
  if (taxonomyLoading.value) return;
  taxonomyLoading.value = true;
  taxonomyError.value = "";
  try {
    const r = await getTaxonomyApi();
    if (r?.code !== 1 || !isTaxonomyData(r.data))
      throw new Error("Invalid taxonomy response");
    taxonomy.value = r.data;
  } catch {
    taxonomyError.value =
      "Strain statistics could not be loaded. Please retry.";
  } finally {
    taxonomyLoading.value = false;
  }
}
async function loadEnvironment() {
  if (environmentLoading.value) return;
  environmentLoading.value = true;
  environmentError.value = "";
  try {
    const r = await getEnvironmentCatalogApi();
    if (r?.code !== 1 || !isEnvironmentCatalog(r.data))
      throw new Error("Invalid environment response");
    catalog.value = r.data;
  } catch {
    environmentError.value =
      "Crop and soil records could not be loaded. Check the statistics service and retry.";
  } finally {
    environmentLoading.value = false;
  }
}
onMounted(() => {
  loadTaxonomy();
  loadEnvironment();
});
</script>

<template>
  <main class="statistics-page">
    <header class="statistics-hero">
      <div>
        <span class="eyebrow">UBERTY / DATA EXPLORER</span>
        <h1>A living library,<br /><em>in perspective.</em></h1>
        <p>
          Explore microbial diversity, crop resilience and the soils that
          connect them.
        </p>
      </div>
      <div class="hero-mark" aria-hidden="true">
        <span class="orbit orbit-one"></span
        ><span class="orbit orbit-two"></span
        ><span class="orbit orbit-three"></span
        ><span class="seed seed-one"></span><span class="seed seed-two"></span
        ><span class="seed seed-three"></span
        ><small>STRAINS / CROPS / SOILS</small>
      </div>
    </header>
    <div class="overview-grid">
      <button
        :class="['overview-card', { selected: active === 'strains' }]"
        @click="active = 'strains'"
      >
        <span class="overview-index">01 / MICROBIAL DIVERSITY</span>
        <div>
          <strong>{{
            taxonomyError || taxonomyLoading ? "--" : fmt(taxonomy.totalStrains)
          }}</strong
          ><span>strain records</span>
        </div>
        <small>Six taxonomic levels <span aria-hidden="true">↗</span></small>
      </button>
      <button
        :class="['overview-card', { selected: active === 'crops' }]"
        @click="active = 'crops'"
      >
        <span class="overview-index">02 / CROP RESILIENCE</span>
        <div>
          <strong>{{
            environmentError || environmentLoading ? "--" : fmt(crops.length)
          }}</strong
          ><span>crop records</span>
        </div>
        <small
          >Salt, drought &amp; heat tolerance
          <span aria-hidden="true">↗</span></small
        >
      </button>
      <button
        :class="['overview-card', { selected: active === 'soils' }]"
        @click="active = 'soils'"
      >
        <span class="overview-index">03 / SOIL ENVIRONMENTS</span>
        <div>
          <strong>{{
            environmentError || environmentLoading ? "--" : fmt(soils.length)
          }}</strong
          ><span>soil records</span>
        </div>
        <small
          >Regional profiles &amp; pH ranges
          <span aria-hidden="true">↗</span></small
        >
      </button>
    </div>
    <nav class="view-tabs" aria-label="Statistics datasets">
      <button
        v-for="tab in [
          { key: 'strains', label: 'Microbial diversity' },
          { key: 'crops', label: 'Crop resilience' },
          { key: 'soils', label: 'Soil environments' },
        ]"
        :key="tab.key"
        :aria-pressed="active === tab.key"
        :class="{ active: active === tab.key }"
        @click="active = tab.key"
      >
        {{ tab.label }}</button
      ><span>DATABASE INSIGHTS</span>
    </nav>
    <section v-if="active === 'strains'" v-loading="taxonomyLoading">
      <div class="error-box" role="alert" v-if="taxonomyError">
        {{ taxonomyError }} <el-button @click="loadTaxonomy">Retry</el-button>
      </div>
      <TaxonomyDashboard v-else-if="!taxonomyLoading" :data="taxonomy" />
    </section>
    <section v-else v-loading="environmentLoading">
      <div class="error-box" role="alert" v-if="environmentError">
        {{ environmentError }}
        <el-button @click="loadEnvironment">Retry</el-button>
      </div>
      <template v-else-if="!environmentLoading">
        <div class="section-intro">
          <div>
            <h2>
              {{
                active === "crops"
                  ? "Adaptation, across the crop library"
                  : "A closer look at soil environments"
              }}
            </h2>
            <p>
              {{
                active === "crops"
                  ? "Compare recorded tolerance categories and explore each crop profile."
                  : "Explore regional coverage, land use and recorded soil pH ranges."
              }}
            </p>
          </div>
          <span class="pill"
            >{{ active === "crops" ? validCropCount : validSoilCount }} /
            {{ active === "crops" ? crops.length : soils.length }} valid numeric
            {{ active === "crops" ? "thresholds" : "pH ranges" }}</span
          >
        </div>
        <div v-if="active === 'crops'" class="chart-pair">
          <article class="data-card">
            <div class="card-heading">
              <div>
                <span class="eyebrow">SALT RESILIENCE</span>
                <h3>Recorded salt tolerance</h3>
              </div>
            </div>
            <StatisticsChart
              v-if="crops.length"
              :option="donutOptions(groupCounts(crops, 'saltTolerance'))"
              label="Crop records by salt tolerance"
            /><el-empty v-else description="No crop records" />
            <p class="footnote">
              Categories use source labels. Unrecorded values remain a separate
              group.
            </p>
          </article>
          <article class="data-card">
            <div class="card-heading">
              <div>
                <span class="eyebrow">CLIMATE RESPONSE</span>
                <h3>Drought &amp; heat tolerance</h3>
              </div>
              <span class="pill">Top 10 labels</span>
            </div>
            <StatisticsChart
              v-if="crops.length"
              :option="
                barOptions(
                  groupCounts(crops, 'droughtHeatTol').slice(0, 10),
                  '#b8995e'
                )
              "
              label="Crop records by drought and heat tolerance"
            /><el-empty v-else description="No crop records" />
            <p class="footnote">
              Combined source labels are retained; these are record counts, not
              performance scores.
            </p>
          </article>
        </div>
        <div v-else class="chart-pair">
          <article class="data-card">
            <div class="card-heading">
              <div>
                <span class="eyebrow">REGIONAL COVERAGE</span>
                <h3>Soil records by province</h3>
              </div>
              <span class="pill">Top 10</span>
            </div>
            <StatisticsChart
              v-if="soils.length"
              :option="barOptions(provinceItems.slice(0, 10), '#6685a0')"
              label="Soil record counts by province"
            /><el-empty v-else description="No soil records" />
            <p class="footnote">
              Database coverage by record count, not land area or sampling
              density.
            </p>
          </article>
          <article class="data-card">
            <div class="card-heading">
              <div>
                <span class="eyebrow">SOIL CHEMISTRY</span>
                <h3>pH range profile</h3>
              </div>
            </div>
            <StatisticsChart
              v-if="soils.length"
              :option="donutOptions(phDistribution(soils))"
              label="Soil pH midpoint categories including missing values"
            /><el-empty v-else description="No soil records" />
            <p class="footnote">
              Grouped by the midpoint of each recorded range: below 6.5,
              6.5–7.5, above 7.5. Missing or invalid ranges are separate.
            </p>
          </article>
        </div>
        <article class="data-card table-card">
          <div class="card-heading record-heading">
            <div>
              <h3>
                {{
                  active === "crops"
                    ? "Crop profiles"
                    : "Regional soil profiles"
                }}
              </h3>
              <p class="muted">
                Charts show all records; the filters below apply to this table.
              </p>
            </div>
            <div class="record-tools">
              <el-select
                v-if="active === 'soils'"
                v-model="province"
                placeholder="All provinces"
                clearable
                aria-label="Filter province"
                ><el-option
                  v-for="item in provinceItems"
                  :key="item.name"
                  :label="item.name"
                  :value="item.name" /></el-select
              ><el-input
                v-model="keyword"
                clearable
                :placeholder="
                  active === 'crops'
                    ? 'Find a crop, use or tolerance...'
                    : 'Find a soil, city or land use...'
                "
                aria-label="Filter records"
              />
            </div>
          </div>
          <el-table
            v-if="active === 'crops'"
            :data="visibleRows"
            row-key="id"
            stripe
            ><el-table-column
              prop="cropName"
              label="Crop"
              min-width="150" /><el-table-column
              prop="scientificName"
              label="Scientific name"
              min-width="200" /><el-table-column
              prop="cropType"
              label="Type"
              min-width="110" /><el-table-column
              prop="usagePurpose"
              label="Uses"
              min-width="160" /><el-table-column
              prop="saltTolerance"
              label="Salt tolerance"
              min-width="125" /><el-table-column
              label="Threshold (dS/m)"
              min-width="150"
              ><template #default="{ row }"
                ><span class="range-value">{{
                  rangeText(
                    row.salinityThresholdRaw,
                    row.salinityThresholdMin,
                    row.salinityThresholdMax
                  )
                }}</span></template
              ></el-table-column
            ><el-table-column
              prop="droughtHeatTol"
              label="Drought / heat"
              min-width="140"
          /></el-table>
          <el-table v-else :data="visibleRows" row-key="id" stripe
            ><el-table-column
              prop="province"
              label="Province"
              min-width="120" /><el-table-column
              prop="city"
              label="City"
              min-width="120" /><el-table-column
              prop="soilTypeName"
              label="Soil type"
              min-width="180" /><el-table-column
              prop="landUse"
              label="Land use"
              min-width="180" /><el-table-column
              label="Recorded pH range"
              min-width="150"
              ><template #default="{ row }"
                ><span class="range-value">{{
                  rangeText(row.defaultPhRange, row.phMin, row.phMax, 14)
                }}</span></template
              ></el-table-column
            ><el-table-column
              prop="regionCode"
              label="Region code"
              min-width="120"
          /></el-table>
          <div class="table-footer">
            <span>{{ filtered.length.toLocaleString() }} matching records</span
            ><el-pagination
              v-model:current-page="page"
              :page-size="10"
              :total="filtered.length"
              layout="prev, pager, next"
              :pager-count="5"
              hide-on-single-page
            />
          </div>
        </article>
      </template>
    </section>
    <footer class="source-note">
      SOURCE / microbial_strains_pro · crop_tolerance_info ·
      soil_properties_info<span
        >Counts represent stored records. Missing measurements are never treated
        as zero.</span
      >
    </footer>
  </main>
</template>

<style>
.statistics-page {
  --forest: #244c3c;
  --muted: #74847b;
  max-width: 1440px;
  margin: 0 auto;
  padding: 32px 36px 40px;
  color: #2e473c;
}
.statistics-page * {
  box-sizing: border-box;
}
.statistics-page > section {
  min-height: 240px;
}
.statistics-hero {
  position: relative;
  overflow: hidden;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 30px 38px;
  border: 1px solid #dce5d8;
  border-radius: 20px;
  background: linear-gradient(115deg, #eef3e9, #f7f8ef 65%, #e7efe3);
}
.statistics-page .eyebrow {
  font-size: 10px;
  letter-spacing: 0.16em;
  color: #698371;
  font-weight: 700;
}
.statistics-hero h1 {
  margin: 16px 0;
  font-size: 38px;
  line-height: 1.15;
  letter-spacing: -1.2px;
  font-weight: 600;
  color: #284d3e;
}
.statistics-hero h1 em {
  font-style: normal;
  font-weight: 400;
  color: #779070;
}
.statistics-hero p {
  font-size: 13px;
  color: #6e8074;
  margin: 0;
  line-height: 1.7;
  max-width: 540px;
}
.hero-mark {
  position: relative;
  height: 180px;
  width: 270px;
  flex-shrink: 0;
}
.orbit {
  position: absolute;
  border: 1px solid #9cb497;
  width: 170px;
  height: 100px;
  border-radius: 50%;
  left: 45px;
  top: 30px;
  transform: rotate(-35deg);
  opacity: 0.55;
}
.orbit-two {
  transform: rotate(35deg);
}
.orbit-three {
  transform: rotate(90deg);
}
.seed {
  position: absolute;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: #6e9377;
  top: 40px;
  left: 60px;
  box-shadow: 0 0 0 7px #6e937718;
}
.seed-two {
  width: 14px;
  height: 14px;
  left: 210px;
  top: 90px;
  background: #bba568;
}
.seed-three {
  left: 118px;
  top: 126px;
  width: 10px;
  height: 10px;
}
.hero-mark small {
  position: absolute;
  bottom: 0;
  width: 100%;
  text-align: center;
  letter-spacing: 0.17em;
  font-size: 9px;
  color: #8c9a87;
}
.overview-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
  margin: 20px 0 26px;
}
.overview-card {
  background: #fff;
  border: 1px solid #dfe7e1;
  border-radius: 14px;
  padding: 21px 24px;
  text-align: left;
  color: #718476;
  cursor: pointer;
  transition: border-color 0.2s;
}
.overview-card.selected {
  border-color: #5c8b6f;
  box-shadow: inset 0 3px #5c8b6f;
}
.overview-card:hover {
  border-color: #5c8b6f;
}
.overview-card:focus-visible {
  outline: 2px solid #287d72;
}
.overview-index {
  font-size: 9px;
  letter-spacing: 0.12em;
}
.overview-card > div {
  display: flex;
  gap: 12px;
  align-items: baseline;
  margin: 12px 0 14px;
}
.overview-card strong {
  font-size: 34px;
  letter-spacing: -1px;
  color: #2e5341;
  font-weight: 600;
}
.overview-card div > span {
  font-size: 12px;
}
.overview-card small {
  font-size: 11px;
  display: flex;
  justify-content: space-between;
}
.view-tabs {
  display: flex;
  align-items: center;
  gap: 26px;
  border-bottom: 1px solid #dce5dd;
  margin-bottom: 25px;
}
.view-tabs button {
  border: 0;
  border-bottom: 3px solid transparent;
  padding: 13px 0;
  background: none;
  color: #7b8b80;
  font-size: 13px;
  cursor: pointer;
}
.view-tabs button.active {
  border-color: #39795a;
  color: #284d3b;
  font-weight: 650;
}
.view-tabs > span {
  margin-left: auto;
  font-size: 9px;
  color: #9aa69c;
  letter-spacing: 0.15em;
}
.statistics-page .chart-pair {
  display: grid;
  grid-template-columns: 1fr 1.35fr;
  gap: 20px;
  margin-bottom: 22px;
}
.statistics-page .data-card {
  min-width: 0;
  background: #fff;
  border: 1px solid #e0e7e1;
  border-radius: 14px;
  padding: 22px 24px;
  box-shadow: 0 5px 20px #29493603;
}
.statistics-page .card-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 15px;
  margin-bottom: 12px;
}
.statistics-page h3 {
  margin: 5px 0;
  font-size: 16px;
  font-weight: 600;
  color: #30533f;
}
.statistics-page .pill {
  border: 1px solid #e3e9e3;
  background: #f5f8f4;
  color: #7a8e7d;
  font-size: 10px;
  padding: 5px 9px;
  border-radius: 20px;
  white-space: nowrap;
}
.statistics-page .footnote {
  border-top: 1px solid #eff2ed;
  padding-top: 12px;
  margin: 4px 0 0;
  line-height: 1.6;
  font-size: 11px;
  color: #8b998d;
  min-height: 46px;
}
.statistics-page .muted {
  font-size: 11px;
  color: #889789;
  margin: 6px 0;
}
.statistics-page .section-intro {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  margin: 3px 0 22px;
}
.section-intro h2 {
  font-size: 20px;
  font-weight: 500;
  margin: 0 0 8px;
}
.section-intro p {
  font-size: 12px;
  color: #859283;
  margin: 0;
}
.statistics-page .record-tools {
  display: flex;
  gap: 10px;
  max-width: 500px;
  width: 48%;
}
.record-tools .el-select {
  width: 160px;
  flex-shrink: 0;
}
.statistics-page .table-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 18px;
  font-size: 11px;
  color: #839283;
}
.statistics-page .range-value {
  font-variant-numeric: tabular-nums;
  color: #37715b;
}
.statistics-page .el-table {
  --el-table-header-bg-color: #f4f7f2;
  --el-table-header-text-color: #768674;
  --el-table-border-color: #edf1eb;
  --el-table-row-hover-bg-color: #f0f5ed;
  font-size: 12px;
}
.statistics-page .el-table th.el-table__cell {
  font-weight: 500;
}
.statistics-page .el-table td.el-table__cell {
  padding: 12px 0;
}
.statistics-page .el-pagination {
  --el-color-primary: #39795a;
}
.statistics-page .source-note {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-top: 24px;
  color: #92a08f;
  font-size: 9px;
  line-height: 1.6;
}
.statistics-page .error-box {
  padding: 30px;
  background: #fff7ec;
  border-radius: 12px;
  color: #856c44;
}
@media (max-width: 1050px) {
  .statistics-page {
    padding: 24px;
  }
  .hero-mark {
    width: 230px;
  }
  .statistics-page .chart-pair {
    grid-template-columns: 1fr 1fr;
  }
  .overview-card {
    padding: 18px;
  }
  .statistics-page .record-heading {
    align-items: flex-start;
    flex-direction: column;
  }
  .statistics-page .record-tools {
    width: 100%;
    max-width: none;
  }
}
@media (max-width: 760px) {
  .statistics-page {
    padding: 16px;
  }
  .statistics-hero {
    padding: 25px;
  }
  .statistics-hero h1 {
    font-size: 30px;
  }
  .hero-mark {
    display: none;
  }
  .overview-grid {
    gap: 8px;
  }
  .overview-card {
    padding: 13px;
  }
  .overview-card strong {
    font-size: 25px;
  }
  .overview-card > div {
    flex-direction: column;
    gap: 0;
  }
  .overview-index {
    font-size: 8px;
  }
  .overview-card small {
    font-size: 9px;
  }
  .statistics-page .chart-pair {
    grid-template-columns: 1fr;
  }
  .view-tabs {
    gap: 18px;
  }
  .view-tabs > span {
    display: none;
  }
  .view-tabs button {
    font-size: 12px;
  }
  .statistics-page .section-intro {
    flex-direction: column;
    align-items: flex-start;
  }
  .statistics-page .data-card {
    padding: 18px;
  }
  .statistics-page .source-note {
    flex-direction: column;
    gap: 5px;
  }
  .statistics-page .record-tools {
    flex-wrap: wrap;
  }
}
</style>

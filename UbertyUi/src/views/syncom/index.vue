<script setup>
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import * as echarts from 'echarts'
import {
  ArrowDown,
  Check,
  DataAnalysis,
  MagicStick,
  Search,
  Setting
} from '@element-plus/icons-vue'

const query = ref('')
const province = ref('Shandong')
const city = ref('Dongying')
const soilType = ref('Coastal saline soil')
const crop = ref('Potato')
const ph = ref(8)
const salinity = ref(3.2)
const usePh = ref(true)
const useSalinity = ref(true)
const generating = ref(false)
const hasGenerated = ref(false)
const activePanels = ref(['location', 'soil', 'crop'])
const radarEl = ref()
const networkEl = ref()
let radarChart
let networkChart

const cities = {
  Shandong: ['Dongying', 'Weifang', 'Qingdao', 'Jinan'],
  Jiangsu: ['Nanjing', 'Yancheng', 'Suzhou', 'Xuzhou'],
  Henan: ['Zhengzhou', 'Kaifeng', 'Luoyang', 'Xinxiang']
}

const soilProfiles = {
  'Coastal saline soil': { ph: 8, salinity: 3.2 },
  'Yellow-brown soil': { ph: 6.8, salinity: 0.8 },
  'Fluvo-aquic soil': { ph: 7.6, salinity: 1.4 },
  'Black soil': { ph: 6.4, salinity: 0.5 }
}

const cropThresholds = {
  Potato: 4,
  Wheat: 6,
  Rice: 3,
  Maize: 2.5,
  Soybean: 5
}

const strains = ref([
  { id: 'UB-SY01', name: 'Bacillus subtilis', score: 94.8, abundance: 23.6, trait: 'Nitrogen fixation', color: '#2d7580' },
  { id: 'UB-SY02', name: 'Pseudomonas fluorescens', score: 92.4, abundance: 21.2, trait: 'Phosphate solubilization', color: '#4e998b' },
  { id: 'UB-SY03', name: 'Azotobacter chroococcum', score: 90.7, abundance: 19.1, trait: 'IAA production', color: '#b8756a' },
  { id: 'UB-SY04', name: 'Bacillus velezensis', score: 89.5, abundance: 18.4, trait: 'ACC deaminase', color: '#8e708e' },
  { id: 'UB-SY05', name: 'Pseudomonas putida', score: 88.9, abundance: 17.7, trait: 'EPS production', color: '#b45f5c' }
])

const currentCities = computed(() => cities[province.value] || [])
const cropThreshold = computed(() => cropThresholds[crop.value])
const inputMode = computed(() => {
  if (usePh.value || useSalinity.value) return 'Region + soil environment + crop'
  return 'Region + crop'
})
const salinityExceeded = computed(
  () => useSalinity.value && salinity.value > cropThreshold.value
)
const filteredStrains = computed(() => {
  const keyword = query.value.trim().toLowerCase()
  if (!keyword) return strains.value
  return strains.value.filter((item) =>
    [item.id, item.name, item.trait].some((value) =>
      value.toLowerCase().includes(keyword)
    )
  )
})

const onProvinceChange = () => {
  city.value = currentCities.value[0]
}

const applySoilProfile = (value) => {
  const profile = soilProfiles[value]
  if (!profile) return
  ph.value = profile.ph
  salinity.value = profile.salinity
}

const renderCharts = () => {
  radarChart?.dispose()
  networkChart?.dispose()

  radarChart = echarts.init(radarEl.value)
  radarChart.setOption({
    color: ['#3c8d82'],
    tooltip: {},
    radar: {
      center: ['50%', '53%'],
      radius: '67%',
      splitNumber: 5,
      indicator: [
        { name: 'Nitrogen\nfixation', max: 100 },
        { name: 'Phosphate\nsolubilization', max: 100 },
        { name: 'IAA\nproduction', max: 100 },
        { name: 'EPS\nproduction', max: 100 },
        { name: 'ACC\ndeaminase', max: 100 }
      ],
      axisName: { color: '#53636a', fontSize: 11, lineHeight: 14 },
      splitArea: { areaStyle: { color: ['#f8fbfa', '#f1f7f5'] } },
      splitLine: { lineStyle: { color: '#cbd9d6' } },
      axisLine: { lineStyle: { color: '#baccc8' } }
    },
    series: [{
      type: 'radar',
      symbol: 'circle',
      symbolSize: 5,
      lineStyle: { width: 2, color: '#347f76' },
      itemStyle: { color: '#347f76' },
      areaStyle: { color: 'rgba(71, 155, 143, .36)' },
      data: [{ value: [82, 91, 86, 74, 88], name: 'Recommended SynCom' }]
    }]
  })

  const nodes = strains.value.map((item, index) => ({
    id: item.id,
    name: item.name.split(' ')[0],
    symbolSize: 34 + (item.abundance - 17) * 3,
    value: item.abundance,
    x: [110, 260, 390, 170, 330][index],
    y: [85, 50, 130, 210, 225][index],
    itemStyle: { color: item.color, borderColor: '#fff', borderWidth: 2 }
  }))
  const links = [
    ['UB-SY01', 'UB-SY02', 96, 'Synergism'],
    ['UB-SY01', 'UB-SY03', 89, 'Commensalism'],
    ['UB-SY01', 'UB-SY04', 82, 'Commensalism'],
    ['UB-SY01', 'UB-SY05', 92, 'Synergism'],
    ['UB-SY02', 'UB-SY03', 87, 'Commensalism'],
    ['UB-SY02', 'UB-SY04', 78, 'Commensalism'],
    ['UB-SY02', 'UB-SY05', 91, 'Synergism'],
    ['UB-SY03', 'UB-SY04', 73, 'Neutralism'],
    ['UB-SY03', 'UB-SY05', 84, 'Commensalism'],
    ['UB-SY04', 'UB-SY05', 76, 'Commensalism']
  ].map(([source, target, score, relation]) => ({
    source,
    target,
    value: score,
    relation,
    lineStyle: {
      color: score >= 90 ? '#398b78' : score >= 75 ? '#6f9f94' : '#a7aeb0',
      width: score >= 90 ? 2.6 : 1.6,
      type: score >= 75 ? 'solid' : 'dashed',
      opacity: 0.8
    }
  }))

  networkChart = echarts.init(networkEl.value)
  networkChart.setOption({
    tooltip: {
      formatter: (params) => params.dataType === 'edge'
        ? `${params.data.relation}<br/>Interaction score: ${params.data.value}`
        : `${params.data.name}<br/>Relative abundance: ${params.data.value}%`
    },
    series: [{
      type: 'graph',
      layout: 'none',
      roam: false,
      draggable: false,
      label: {
        show: true,
        position: 'bottom',
        color: '#344a50',
        fontSize: 11
      },
      edgeSymbol: ['none', 'none'],
      emphasis: { focus: 'adjacency' },
      data: nodes,
      links
    }]
  })
}

const generateSyncom = async () => {
  generating.value = true
  await new Promise((resolve) => setTimeout(resolve, 650))
  hasGenerated.value = true
  generating.value = false
  await nextTick()
  renderCharts()
  document.querySelector('.results-section')?.scrollIntoView({
    behavior: 'smooth',
    block: 'start'
  })
}

const resizeCharts = () => {
  radarChart?.resize()
  networkChart?.resize()
}
window.addEventListener('resize', resizeCharts)

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  radarChart?.dispose()
  networkChart?.dispose()
})
</script>

<template>
  <div class="syncom-page">
    <div class="molecule molecule-one"></div>
    <div class="molecule molecule-two"></div>

    <section class="portal">
      <header class="portal-heading">
        <div class="heading-icon">
          <el-icon><DataAnalysis /></el-icon>
        </div>
        <div>
          <p>UBERTY SYNTHETIC MICROBIOME</p>
          <h1>Synthetic Microbial Community Design Portal</h1>
          <span>Environment-aware strain selection and intelligent community assembly</span>
        </div>
      </header>

      <div class="search-row">
        <label for="microbe-search">Microbe Design Search</label>
        <div class="search-box">
          <input
            id="microbe-search"
            v-model="query"
            type="search"
            placeholder="Search microbes, conditions, or functions..."
          />
          <button type="button" aria-label="Search">
            <el-icon><Search /></el-icon>
          </button>
        </div>
      </div>

      <div class="mode-strip">
        <span class="mode-dot"></span>
        <div>
          <small>ACTIVE INPUT MODE</small>
          <strong>{{ inputMode }}</strong>
        </div>
        <p>User-entered soil values override regional database defaults.</p>
      </div>

      <el-collapse v-model="activePanels" class="design-form">
        <el-collapse-item name="location">
          <template #title>
            <span class="step-number">01</span>
            <span class="step-title">Select Region</span>
            <span class="step-summary">{{ province }} · {{ city }}</span>
          </template>
          <div class="field-grid">
            <label>
              <span>Province</span>
              <el-select v-model="province" @change="onProvinceChange">
                <el-option v-for="item in Object.keys(cities)" :key="item" :label="item" :value="item" />
              </el-select>
            </label>
            <label>
              <span>City</span>
              <el-select v-model="city">
                <el-option v-for="item in currentCities" :key="item" :label="item" :value="item" />
              </el-select>
            </label>
          </div>
        </el-collapse-item>

        <el-collapse-item name="soil">
          <template #title>
            <span class="step-number">02</span>
            <span class="step-title">Define Soil Environment</span>
            <span class="step-summary">{{ soilType }}</span>
          </template>
          <div class="field-grid soil-grid">
            <label class="wide-field">
              <span>Soil type</span>
              <el-select v-model="soilType" @change="applySoilProfile">
                <el-option v-for="(_, item) in soilProfiles" :key="item" :label="item" :value="item" />
              </el-select>
            </label>

            <div class="parameter-card">
              <div class="parameter-head">
                <div>
                  <strong>Soil pH</strong>
                  <small>Growth compatibility filter</small>
                </div>
                <el-switch v-model="usePh" />
              </div>
              <div :class="['parameter-control', { disabled: !usePh }]">
                <el-slider v-model="ph" :min="4" :max="10" :step="0.1" :disabled="!usePh" />
                <el-input-number v-model="ph" :min="4" :max="10" :step="0.1" :precision="1" :disabled="!usePh" />
              </div>
              <div class="range-labels"><span>Acidic 4.0</span><span>Neutral 7.0</span><span>Alkaline 10.0</span></div>
            </div>

            <div class="parameter-card">
              <div class="parameter-head">
                <div>
                  <strong>Soil salinity</strong>
                  <small>Electrical conductivity, dS/m</small>
                </div>
                <el-switch v-model="useSalinity" />
              </div>
              <div :class="['parameter-control', { disabled: !useSalinity }]">
                <el-slider v-model="salinity" :min="0" :max="12" :step="0.1" :disabled="!useSalinity" />
                <el-input-number v-model="salinity" :min="0" :max="12" :step="0.1" :precision="1" :disabled="!useSalinity" />
              </div>
              <div class="range-labels"><span>Low</span><span>Moderate</span><span>High</span></div>
            </div>
          </div>
        </el-collapse-item>

        <el-collapse-item name="crop">
          <template #title>
            <span class="step-number">03</span>
            <span class="step-title">Select Crop</span>
            <span class="step-summary">{{ crop }} · threshold {{ cropThreshold }} dS/m</span>
          </template>
          <div class="crop-row">
            <label>
              <span>Crop type</span>
              <el-select v-model="crop">
                <el-option v-for="(_, item) in cropThresholds" :key="item" :label="item" :value="item" />
              </el-select>
            </label>
            <div class="threshold-card">
              <small>CROP SALINITY THRESHOLD</small>
              <strong>{{ cropThreshold }} <span>dS/m</span></strong>
              <p>This threshold is used for suitability guidance and does not reduce the strain score.</p>
            </div>
          </div>
        </el-collapse-item>
      </el-collapse>

      <div v-if="salinityExceeded" class="salinity-warning">
        <span>!</span>
        <p>
          Current soil salinity exceeds the tolerance threshold for {{ crop }} and may affect normal growth.
          Soil improvement is recommended; the system will still identify the most suitable salt-tolerant SynCom.
        </p>
      </div>

      <div class="generate-wrap">
        <button class="generate-button" type="button" :disabled="generating" @click="generateSyncom">
          <el-icon :class="{ spinning: generating }"><Setting /></el-icon>
          <span>{{ generating ? 'ANALYZING 15,504 COMBINATIONS...' : 'GENERATE SYNCOM' }}</span>
        </button>
        <p>Top 20 compatible strains · Five-member community · Pairwise interaction scoring</p>
      </div>

      <section v-if="hasGenerated" class="results-section">
        <div class="result-heading">
          <div>
            <p>RECOMMENDATION COMPLETE</p>
            <h2>Recommended Synthetic Microbial Community</h2>
          </div>
          <div class="result-score">
            <small>Interaction score</small>
            <strong>88.3</strong>
            <span>/ 100</span>
          </div>
        </div>

        <div class="metrics">
          <div><span>20</span><small>Candidate strains</small></div>
          <div><span>15,504</span><small>Communities evaluated</small></div>
          <div><span>5</span><small>Selected members</small></div>
          <div><span>High</span><small>Functional coverage</small></div>
        </div>

        <div class="strain-table">
          <div class="table-head">
            <span>Strain ID</span>
            <span>Genus / Species</span>
            <span>Primary function</span>
            <span>Compatibility</span>
            <span>Relative abundance</span>
          </div>
          <div v-for="item in filteredStrains" :key="item.id" class="table-row">
            <strong>{{ item.id }}</strong>
            <em>{{ item.name }}</em>
            <span>{{ item.trait }}</span>
            <span class="score-cell"><i :style="{ width: `${item.score}%` }"></i><b>{{ item.score }}</b></span>
            <span class="abundance-cell">
              <i :style="{ width: `${item.abundance * 3.4}%`, background: item.color }"></i>
              <b>{{ item.abundance }}%</b>
            </span>
          </div>
          <div v-if="filteredStrains.length === 0" class="empty-result">
            No recommended member matches “{{ query }}”.
          </div>
        </div>

        <div class="visual-grid">
          <article class="visual-card">
            <div class="visual-title">
              <div class="mini-icon"><el-icon><DataAnalysis /></el-icon></div>
              <div>
                <h3>Community Functional Traits</h3>
                <p>Aggregated PGPR performance of the five recommended strains</p>
              </div>
            </div>
            <div ref="radarEl" class="chart"></div>
            <div class="chart-note">
              <el-icon><Check /></el-icon>
              Balanced coverage across nitrogen fixation, phosphate solubilization, IAA, EPS and ACC.
            </div>
          </article>

          <article class="visual-card">
            <div class="visual-title">
              <div class="mini-icon"><el-icon><MagicStick /></el-icon></div>
              <div>
                <h3>Microbial Interaction Network</h3>
                <p>Pairwise relationships at pH {{ ph.toFixed(1) }} and {{ salinity.toFixed(1) }} dS/m</p>
              </div>
            </div>
            <div ref="networkEl" class="chart"></div>
            <div class="network-legend">
              <span><i class="synergy"></i>Synergism</span>
              <span><i class="commensal"></i>Commensalism</span>
              <span><i class="neutral"></i>Neutralism</span>
            </div>
          </article>
        </div>

        <div class="method-note">
          <el-icon><ArrowDown /></el-icon>
          <div>
            <strong>How this recommendation was selected</strong>
            <p>
              Environmental compatibility (40), functional complementarity (40), and low functional redundancy
              (20) were evaluated across every strain pair. User-entered soil measurements took priority over
              regional defaults.
            </p>
          </div>
        </div>
      </section>
    </section>
  </div>
</template>

<style scoped>
.syncom-page {
  --ink: #20363b;
  --muted: #6c7b80;
  --teal: #347d76;
  --teal-dark: #225d59;
  --line: #d9e2e2;
  position: relative;
  min-height: calc(100vh - 66px);
  padding: 34px 30px 70px;
  overflow: hidden;
  font-family: Inter, "Helvetica Neue", Arial, sans-serif;
  color: var(--ink);
  background:
    radial-gradient(circle at 8% 15%, rgba(73, 135, 131, 0.1) 0 3px, transparent 4px),
    radial-gradient(circle at 91% 74%, rgba(73, 135, 131, 0.1) 0 3px, transparent 4px),
    linear-gradient(135deg, #f8faf9 0%, #eef2f4 48%, #f5f7f7 100%);
  background-size: 58px 58px, 72px 72px, auto;
}

.syncom-page::before,
.syncom-page::after {
  position: absolute;
  width: 300px;
  height: 300px;
  border: 1px solid rgba(73, 118, 117, 0.08);
  content: "";
  transform: rotate(30deg);
}

.syncom-page::before {
  top: 90px;
  left: -190px;
}

.syncom-page::after {
  right: -210px;
  bottom: 110px;
}

.portal {
  position: relative;
  z-index: 1;
  max-width: 1120px;
  margin: 0 auto;
}

.portal-heading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 18px;
  margin-bottom: 27px;
  text-align: left;
}

.heading-icon {
  display: grid;
  width: 54px;
  height: 54px;
  place-items: center;
  border-radius: 15px;
  color: #fff;
  background: linear-gradient(145deg, #4f9a91, #2c6e68);
  box-shadow: 0 10px 24px rgba(44, 110, 104, 0.2);
}

.heading-icon .el-icon {
  font-size: 28px;
}

.portal-heading p,
.result-heading p {
  margin: 0 0 6px;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.2em;
  color: #4a8d85;
}

.portal-heading h1 {
  margin: 0;
  font-size: clamp(27px, 3vw, 40px);
  line-height: 1.15;
  letter-spacing: -0.035em;
}

.portal-heading span {
  display: block;
  margin-top: 7px;
  font-size: 14px;
  color: var(--muted);
}

.search-row {
  display: grid;
  grid-template-columns: 210px minmax(0, 1fr);
  align-items: center;
  gap: 18px;
  margin: 0 auto 18px;
}

.search-row label {
  font-size: 20px;
  font-weight: 650;
}

.search-box {
  display: flex;
  height: 48px;
  overflow: hidden;
  border: 1px solid #cad6d7;
  border-radius: 11px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(39, 65, 70, 0.07);
}

.search-box input {
  flex: 1;
  min-width: 0;
  padding: 0 17px;
  border: 0;
  outline: 0;
  font-size: 15px;
  color: var(--ink);
  background: transparent;
}

.search-box button {
  width: 58px;
  border: 0;
  color: #fff;
  background: linear-gradient(135deg, #347d76, #315f91);
  cursor: pointer;
}

.search-box .el-icon {
  font-size: 21px;
}

.mode-strip {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  margin-bottom: 13px;
  border: 1px solid #d5e3e0;
  border-radius: 10px;
  background: rgba(241, 248, 246, 0.9);
}

.mode-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #4b9489;
  box-shadow: 0 0 0 4px rgba(75, 148, 137, 0.14);
}

.mode-strip small {
  display: block;
  margin-bottom: 2px;
  font-size: 8px;
  font-weight: 800;
  letter-spacing: 0.15em;
  color: #718682;
}

.mode-strip strong {
  font-size: 12px;
}

.mode-strip p {
  margin: 0 0 0 auto;
  font-size: 11px;
  color: #71807f;
}

.design-form {
  border: 0;
}

.design-form :deep(.el-collapse-item) {
  margin-bottom: 10px;
  overflow: hidden;
  border: 1px solid #d1dbdc;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.92);
  box-shadow: 0 5px 16px rgba(28, 57, 64, 0.045);
}

.design-form :deep(.el-collapse-item__header) {
  height: 54px;
  padding: 0 17px;
  border: 0;
  color: var(--ink);
  background: #fff;
}

.design-form :deep(.el-collapse-item__wrap) {
  border: 0;
  background: #f8faf9;
}

.design-form :deep(.el-collapse-item__content) {
  padding: 17px;
}

.step-number {
  display: grid;
  width: 29px;
  height: 29px;
  margin-right: 11px;
  place-items: center;
  border-radius: 8px;
  font-size: 10px;
  font-weight: 800;
  color: #fff;
  background: #487f7a;
}

.step-title {
  font-size: 15px;
  font-weight: 750;
}

.step-summary {
  margin-left: auto;
  padding-right: 14px;
  font-size: 12px;
  color: #758286;
}

.field-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.field-grid label,
.crop-row label {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.field-grid label > span,
.crop-row label > span {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.05em;
  color: #68777a;
  text-transform: uppercase;
}

.field-grid :deep(.el-select),
.crop-row :deep(.el-select) {
  width: 100%;
}

.field-grid :deep(.el-input__wrapper),
.crop-row :deep(.el-input__wrapper) {
  min-height: 40px;
  border-radius: 7px;
  box-shadow: 0 0 0 1px #cbd6d8 inset;
}

.soil-grid {
  grid-template-columns: 1fr 1fr;
}

.wide-field {
  grid-column: 1 / -1;
}

.parameter-card {
  padding: 15px;
  border: 1px solid #d8e1e1;
  border-radius: 8px;
  background: #fff;
}

.parameter-head,
.parameter-control {
  display: flex;
  align-items: center;
  gap: 18px;
}

.parameter-head {
  justify-content: space-between;
}

.parameter-head strong {
  display: block;
  font-size: 14px;
}

.parameter-head small {
  display: block;
  margin-top: 3px;
  font-size: 10px;
  color: #899497;
}

.parameter-control {
  margin-top: 15px;
}

.parameter-control :deep(.el-slider) {
  flex: 1;
}

.parameter-control :deep(.el-slider__bar) {
  background: #478b82;
}

.parameter-control :deep(.el-slider__button) {
  border-color: #478b82;
}

.parameter-control.disabled {
  opacity: 0.45;
}

.range-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 2px;
  font-size: 9px;
  color: #94a0a2;
}

.crop-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 15px;
}

.threshold-card {
  display: grid;
  grid-template-columns: 1fr auto;
  align-items: center;
  padding: 12px 15px;
  border: 1px solid #d6e3df;
  border-radius: 8px;
  background: #eef7f4;
}

.threshold-card small {
  font-size: 9px;
  font-weight: 800;
  letter-spacing: 0.12em;
  color: #6e8580;
}

.threshold-card strong {
  grid-row: span 2;
  font-size: 26px;
  color: #32776e;
}

.threshold-card strong span {
  font-size: 11px;
}

.threshold-card p {
  margin: 5px 0 0;
  font-size: 10px;
  line-height: 1.4;
  color: #6d7e7b;
}

.salinity-warning {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 13px 16px;
  margin-top: 12px;
  border: 1px solid #eccf9c;
  border-radius: 9px;
  color: #805613;
  background: #fff8e9;
}

.salinity-warning > span {
  display: grid;
  flex: 0 0 23px;
  height: 23px;
  place-items: center;
  border-radius: 50%;
  font-weight: 800;
  color: #fff;
  background: #c98b2a;
}

.salinity-warning p {
  margin: 1px 0 0;
  font-size: 12px;
  line-height: 1.5;
}

.generate-wrap {
  padding: 19px 0 13px;
  text-align: center;
}

.generate-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-width: 270px;
  height: 54px;
  padding: 0 28px;
  border: 2px solid rgba(255, 255, 255, 0.7);
  border-radius: 11px;
  color: #fff;
  background: linear-gradient(135deg, #438b60, #2f7651);
  box-shadow: 0 7px 18px rgba(42, 115, 75, 0.28), 0 0 0 3px rgba(56, 135, 86, 0.16);
  cursor: pointer;
}

.generate-button:disabled {
  cursor: wait;
}

.generate-button .el-icon {
  font-size: 21px;
}

.generate-wrap > p {
  margin: 12px 0 0;
  font-size: 10px;
  letter-spacing: 0.035em;
  color: #899496;
}

.spinning {
  animation: spin 0.9s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.results-section {
  padding-top: 15px;
  scroll-margin-top: 84px;
}

.result-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  padding: 22px 25px;
  border-radius: 13px 13px 0 0;
  color: #fff;
  background: linear-gradient(110deg, #254d50, #376f6b);
}

.result-heading p {
  color: #93d1c8;
}

.result-heading h2 {
  margin: 0;
  font-size: 23px;
  font-weight: 650;
}

.result-score {
  white-space: nowrap;
}

.result-score small {
  display: block;
  margin-bottom: 3px;
  font-size: 9px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #c2dcda;
}

.result-score strong {
  font-size: 34px;
  font-weight: 650;
}

.result-score span {
  font-size: 12px;
  color: #c5d8d6;
}

.metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border-right: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  border-left: 1px solid var(--line);
  background: #fff;
}

.metrics div {
  padding: 15px 20px;
  border-right: 1px solid var(--line);
}

.metrics div:last-child {
  border-right: 0;
}

.metrics span,
.metrics small {
  display: block;
}

.metrics span {
  margin-bottom: 3px;
  font-size: 20px;
  font-weight: 750;
  color: #2c706a;
}

.metrics small {
  font-size: 10px;
  color: #79878a;
}

.strain-table {
  margin-top: 13px;
  overflow: hidden;
  border: 1px solid #d8e0e1;
  border-radius: 10px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(36, 61, 67, 0.06);
}

.table-head,
.table-row {
  display: grid;
  grid-template-columns: 0.75fr 1.3fr 1.35fr 1.15fr 1.25fr;
  align-items: center;
  gap: 13px;
  min-height: 46px;
  padding: 0 17px;
}

.table-head {
  min-height: 39px;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.05em;
  color: #617175;
  text-transform: uppercase;
  background: #edf2f2;
}

.table-row {
  border-top: 1px solid #edf0f0;
  font-size: 12px;
}

.table-row strong {
  color: #316e6a;
}

.table-row em {
  font-family: Georgia, "Times New Roman", serif;
  font-size: 13px;
}

.score-cell,
.abundance-cell {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
}

.score-cell::before,
.abundance-cell::before {
  position: absolute;
  top: 50%;
  left: 0;
  width: 70%;
  height: 8px;
  border-radius: 99px;
  content: "";
  background: #e6ebeb;
  transform: translateY(-50%);
}

.score-cell i,
.abundance-cell i {
  position: relative;
  z-index: 1;
  display: block;
  max-width: 70%;
  height: 8px;
  border-radius: 99px;
  background: #4c9289;
}

.score-cell b,
.abundance-cell b {
  z-index: 1;
  margin-left: auto;
  font-size: 11px;
}

.empty-result {
  padding: 28px;
  text-align: center;
  color: #7a888b;
}

.visual-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 13px;
  margin-top: 13px;
}

.visual-card {
  padding: 20px;
  border: 1px solid #d8e0e1;
  border-radius: 11px;
  background: #fff;
  box-shadow: 0 8px 24px rgba(36, 61, 67, 0.055);
}

.visual-title {
  display: flex;
  align-items: center;
  gap: 11px;
}

.mini-icon {
  display: grid;
  flex: 0 0 36px;
  height: 36px;
  place-items: center;
  border-radius: 9px;
  color: #367970;
  background: #e7f2ef;
}

.visual-title h3 {
  margin: 0;
  font-size: 15px;
}

.visual-title p {
  margin: 4px 0 0;
  font-size: 10px;
  color: #849093;
}

.chart {
  width: 100%;
  height: 340px;
}

.chart-note {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  padding: 9px 11px;
  border-radius: 7px;
  font-size: 10px;
  line-height: 1.45;
  color: #4f6e68;
  background: #edf7f4;
}

.chart-note .el-icon {
  flex: 0 0 auto;
  margin-top: 1px;
}

.network-legend {
  display: flex;
  justify-content: center;
  gap: 18px;
  font-size: 9px;
  color: #687679;
}

.network-legend span {
  display: flex;
  align-items: center;
  gap: 5px;
}

.network-legend i {
  width: 22px;
  border-top: 2px solid;
}

.network-legend .synergy { border-color: #398b78; }
.network-legend .commensal { border-color: #6f9f94; }
.network-legend .neutral { border-color: #a7aeb0; border-top-style: dashed; }

.method-note {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 16px 18px;
  margin-top: 13px;
  border: 1px solid #d4dfdf;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.78);
}

.method-note > .el-icon {
  flex: 0 0 auto;
  margin-top: 2px;
  color: #3a7e76;
}

.method-note strong {
  font-size: 12px;
}

.method-note p {
  margin: 5px 0 0;
  font-size: 10px;
  line-height: 1.5;
  color: #778487;
}

@media (max-width: 900px) {
  .search-row {
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .visual-grid {
    grid-template-columns: 1fr;
  }

  .table-head,
  .table-row {
    grid-template-columns: 0.8fr 1.3fr 1fr 1fr;
  }

  .table-head span:nth-child(3),
  .table-row > span:nth-child(3) {
    display: none;
  }
}

@media (max-width: 640px) {
  .syncom-page {
    padding: 22px 13px 45px;
  }

  .portal-heading {
    align-items: flex-start;
  }

  .heading-icon {
    display: none;
  }

  .portal-heading h1 {
    font-size: 26px;
  }

  .mode-strip {
    align-items: flex-start;
  }

  .mode-strip p {
    display: none;
  }

  .step-summary {
    display: none;
  }

  .field-grid,
  .soil-grid,
  .crop-row {
    grid-template-columns: 1fr;
  }

  .metrics {
    grid-template-columns: repeat(2, 1fr);
  }

  .metrics div:nth-child(2) {
    border-right: 0;
  }

  .metrics div:nth-child(-n+2) {
    border-bottom: 1px solid var(--line);
  }

  .result-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .table-head,
  .table-row {
    grid-template-columns: 0.8fr 1.4fr 1fr;
  }

  .table-head span:nth-child(4),
  .table-row > span:nth-child(4) {
    display: none;
  }

  .chart {
    height: 300px;
  }
}
</style>

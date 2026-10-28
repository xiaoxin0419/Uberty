<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { cropSalinityEstimate } from './salinityConversion.mjs'
import { genusName, genusPalette, metabolicNetworkOptions, metabolicHeatmapOptions } from './metabolicCharts.mjs'
import {
  ArrowDown,
  Check,
  DataAnalysis,
  MagicStick,
  Setting
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  fetchCitiesApi,
  fetchSoilTypesApi,
  fetchSyncomMetaApi,
  recommendSyncomApi
} from '@/api/syncom'

const province = ref('')
const city = ref('')
const soilType = ref('')
const crop = ref('')
const ph = ref(null)
const salinity = ref(null)
const generating = ref(false)
const hasGenerated = ref(false)
const detailsVisible = ref(false)
const detailsEl = ref()
const result = ref(null)
const activePanels = ref(['location', 'crop', 'soil'])
const radarEl = ref()
const networkEl = ref()
const mipHeatmapEl = ref()
const mroHeatmapEl = ref()
let mipHeatmapChart
let mroHeatmapChart
let radarChart
let networkChart

const nodeColors = ['#2d7580', '#4e998b', '#b8756a', '#8e708e', '#b45f5c']

// ---- 级联元数据（来自后端 /api/syncom/meta，soil_properties_info / crop_tolerance_info） ----
const meta = ref({ provinces: [], crops: [] })
const provinces = computed(() => meta.value.provinces || [])
const cities = ref([])
/** 当前省份+城市下的土壤类型（含默认 pH 区间） */
const soilTypes = ref([])
/** 作物列表：{ cropName, salinityThresholdRaw, ... } */
const cropOptions = computed(() => meta.value.crops || [])

const selectedSoil = computed(() =>
  soilTypes.value.find((s) => s.soilTypeName === soilType.value) || null
)
const selectedCrop = computed(() =>
  cropOptions.value.find((c) => c.cropName === crop.value) || null
)
/** 当前所选土壤的默认 pH 区间，展示用 */
const regionPhRange = computed(() => selectedSoil.value?.defaultPhRange || '—')

const locationLabel = computed(() => {
  const parts = [province.value, city.value].filter(Boolean)
  return parts.length ? parts.join(' › ') : '—'
})

const inputMode = computed(() => {
  if (result.value) {
    return 'Region + soil environment + crop'
  }
  return 'Waiting for input…'
})

const selectedSolutionIndex = ref(0)
const metabolicResult = computed(() => result.value?.metabolicRanking)
const finalCommunities = computed(() => metabolicResult.value?.topCommunities || [])
const selectedCommunity = computed(() => finalCommunities.value[selectedSolutionIndex.value])
const displayedSolutions = computed(() => finalCommunities.value.length
  ? finalCommunities.value.map(c => c.solution) : (result.value?.paretoSolutions || []))
const selectedSolution = computed(() => displayedSolutions.value[selectedSolutionIndex.value])
const taxonomyColors = computed(() => genusPalette(finalCommunities.value))
const selectedTaxonomyColors = computed(() => Object.fromEntries(
  [...new Set((selectedCommunity.value?.nodes || []).map(genusName))]
    .map(genus => [genus, taxonomyColors.value[genus]])
))
const chooseCommunity = async row => {
  const index = finalCommunities.value.findIndex(c => c.solution.key === row.solution.key)
  if (index < 0) return
  selectedSolutionIndex.value = index
  detailsVisible.value = true
  await nextTick()
  detailsEl.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
const syncomMembers = computed(() => selectedSolution.value?.members || [])
const pairwise = computed(() => selectedSolution.value?.pairwise || [])
const formatObjective = value => value == null ? '--' : Number(value).toFixed(4)
const formatPgpr = value => value == null || !Number.isFinite(Number(value)) ? '--' : Number(value).toFixed(3)


const onProvinceChange = async () => {
  city.value = ''
  soilType.value = ''
  soilTypes.value = []
  cities.value = []
  if (!province.value) return
  try {
    const res = await fetchCitiesApi(province.value)
    if (res && res.code) {
      cities.value = res.data || []
    }
  } catch (err) {
    console.error('[syncom] fetch cities failed', err)
  }
}

const onCityChange = async () => {
  soilType.value = ''
  soilTypes.value = []
  if (!province.value || !city.value) return
  try {
    const res = await fetchSoilTypesApi(province.value, city.value)
    if (res && res.code) {
      soilTypes.value = res.data || []
      if (soilTypes.value.length) {
        const first = soilTypes.value[0]
        soilType.value = first.soilTypeName
        if (first.phMin != null && first.phMax != null) {
          const mid = (Number(first.phMin) + Number(first.phMax)) / 2
          ph.value = Math.round(mid * 10) / 10
        }
      }
    }
  } catch (err) {
    console.error('[syncom] fetch soil types failed', err)
  }
}

const onSoilTypeChange = () => {
  const s = selectedSoil.value
  if (s && s.phMin != null && s.phMax != null) {
    const mid = (Number(s.phMin) + Number(s.phMax)) / 2
    ph.value = Math.round(mid * 10) / 10
  }
}

// Crop EC thresholds provide an editable scenario estimate, not a soil measurement.
const cropEstimate = computed(() => cropSalinityEstimate(selectedCrop.value))
const cropThresholdLabel = computed(() => cropEstimate.value?.label || selectedCrop.value?.salinityThresholdRaw || '--')
const autoSalinity = ref(null)
const isAutoSalinity = computed(() => autoSalinity.value != null && salinity.value === autoSalinity.value)
const onCropChange = () => {
  const estimate = cropEstimate.value
  if (estimate) {
    autoSalinity.value = estimate.percent
    salinity.value = estimate.percent
  } else {
    if (isAutoSalinity.value) salinity.value = null
    autoSalinity.value = null
    if (selectedCrop.value) ElMessage.info('No numeric crop threshold available. Please enter soil salinity in % (w/v).')
  }
}

const loadMeta = async () => {
  try {
    const res = await fetchSyncomMetaApi()
    if (res && res.code) {
      meta.value = res.data || { provinces: [], crops: [] }
    } else {
      ElMessage.error('Failed to load meta')
    }
  } catch (err) {
    console.error('[syncom] load meta failed', err)
    ElMessage.error(`Load meta failed: ${err?.message || err}`)
  }
}

const pgprLabel = {
  nitrogenFixation: 'NF',
  phosphateSolubilization: 'PS',
  iaa: 'IAA',
  eps: 'EPS',
  acc: 'ACC'
}
const dominantFunction = (detail) => {
  const map = {
    nitrogenFixation: 'Nitrogen fixation',
    phosphateSolubilization: 'Phosphate solubilization',
    iaa: 'IAA production',
    eps: 'EPS production',
    acc: 'ACC deaminase'
  }
  const entries = Object.entries(detail || {})
  if (!entries.length) return '-'
  const [key] = entries.sort((a, b) => b[1] - a[1])[0]
  return map[key] || key
}
// Clear both tracked instances and any surviving DOM-bound instance (e.g. after HMR).
const disposeCharts = () => {
  const charts = new Set([radarChart, networkChart, mipHeatmapChart, mroHeatmapChart])
  for (const el of [radarEl.value, networkEl.value, mipHeatmapEl.value, mroHeatmapEl.value]) {
    if (el) charts.add(echarts.getInstanceByDom(el))
  }
  for (const chart of charts) if (chart && !chart.isDisposed()) chart.dispose()
  radarChart = networkChart = mipHeatmapChart = mroHeatmapChart = undefined
}

const renderCharts = () => {
  disposeCharts()
  if (radarEl.value) {
    const means = selectedSolution.value?.meanFunctions || {}
    radarChart = echarts.init(radarEl.value)
    radarChart.setOption({
      tooltip: {},
      radar: { indicator: Object.entries(pgprLabel).map(([key, name]) => ({ name, max: 1 })) },
      series: [{ type: 'radar', data: [{
        name: 'Mean normalized PGPR', value: Object.keys(pgprLabel).map(key => means[key] ?? 0)
      }] }]
    })
  }
  if (selectedCommunity.value) {
    const community = selectedCommunity.value
    const max = metabolicResult.value.mipColorMax
    if (networkEl.value) {
      networkChart = echarts.init(networkEl.value)
      networkChart.setOption(metabolicNetworkOptions(community, taxonomyColors.value, max))
    }
    if (mipHeatmapEl.value) {
      mipHeatmapChart = echarts.init(mipHeatmapEl.value)
      mipHeatmapChart.setOption(metabolicHeatmapOptions(community, 'mip', max, taxonomyColors.value))
    }
    if (mroHeatmapEl.value) {
      mroHeatmapChart = echarts.init(mroHeatmapEl.value)
      mroHeatmapChart.setOption(metabolicHeatmapOptions(community, 'mro', max, taxonomyColors.value))
    }
  } else if (networkEl.value) {
    networkChart = echarts.init(networkEl.value)
    networkChart.setOption({
      tooltip: { formatter: params => params.dataType === 'edge'
        ? `Bray-Curtis: ${formatObjective(params.data.bc)}<br/>Jaccard distance: ${formatObjective(params.data.jac)}`
        : `Ci: ${formatObjective(params.data.value)}` },
      series: [{ type: 'graph', layout: 'circular', roam: false,
        label: { show: true, position: 'bottom' },
        data: syncomMembers.value.map((item, index) => ({
          id: String(item.id), name: item.number || String(item.id), value: item.closeness,
          symbolSize: 35, itemStyle: { color: nodeColors[index % nodeColors.length] }
        })),
        links: pairwise.value.map(pair => ({
          source: String(pair.strainAId), target: String(pair.strainBId),
          bc: pair.brayCurtis, jac: pair.jaccardDistance,
          lineStyle: { width: 1 + 4 * pair.brayCurtis, color: '#3c8d82' }
        }))
      }]
    })
  }
}

// Vue tables and ECharts must follow the same reactive selection, including new
// results at the same index, in-place data updates and recreated chart containers.
watch(
  [selectedSolution, selectedCommunity, taxonomyColors, () => metabolicResult.value?.mipColorMax,
    radarEl, networkEl, mipHeatmapEl, mroHeatmapEl],
  renderCharts,
  { flush: 'post', deep: true }
)

const generateSyncom = async () => {
  // Both targets are required; salinity uses % (w/v).
  if (salinity.value === null || salinity.value === undefined || Number.isNaN(Number(salinity.value))) {
    ElMessage.warning('Soil salinity in % (w/v) is required')
    return
  }
  if (ph.value === null || ph.value === undefined || Number.isNaN(Number(ph.value))) {
    ElMessage.warning('Soil pH is required for Gaussian EWM-TOPSIS ranking')
    return
  }
  detailsVisible.value = false
  disposeCharts()
  generating.value = true
  try {
    const res = await recommendSyncomApi({
      province: province.value,
      city: city.value,
      soilType: soilType.value,
      crop: crop.value,
      ph: ph.value,
      salinity: salinity.value
    })
    if (res && res.code) {
      selectedSolutionIndex.value = 0
      result.value = res.data
      hasGenerated.value = true
      await nextTick()
      document.querySelector('.results-section')?.scrollIntoView({
        behavior: 'smooth',
        block: 'start'
      })
    } else {
      ElMessage.error(res?.msg || 'Recommendation failed')
    }
  } catch (err) {
    console.error('[syncom] recommend failed', err)
    ElMessage.error(`Recommendation failed: ${err?.message || err}`)
  } finally {
    generating.value = false
  }
}

const resizeCharts = () => {
  radarChart?.resize()
  networkChart?.resize()
  mipHeatmapChart?.resize()
  mroHeatmapChart?.resize()
}
window.addEventListener('resize', resizeCharts)

onMounted(() => {
  loadMeta()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  disposeCharts()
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
        </div>
      </header>

      <div class="mode-strip">
        <span class="mode-dot"></span>
        <div>
          <small>ACTIVE INPUT MODE</small>
          <strong>{{ inputMode }}</strong>
        </div>
        <p>Modeled strains are filtered and ranked by Gaussian EWM-TOPSIS using pH and salinity (both required; salinity in % w/v).</p>
      </div>

      <el-collapse v-model="activePanels" class="design-form">
        <el-collapse-item name="location">
          <template #title>
            <span class="step-number">01</span>
            <span class="step-title">Select Region</span>
            <span class="step-summary">{{ locationLabel }}</span>
          </template>
          <div class="field-grid">
            <label>
              <span>Province</span>
              <el-select v-model="province" filterable @change="onProvinceChange">
                <el-option v-for="item in provinces" :key="item" :label="item" :value="item" />
              </el-select>
            </label>
            <label>
              <span>City</span>
              <el-select v-model="city" filterable @change="onCityChange">
                <el-option v-for="item in cities" :key="item" :label="item" :value="item" />
              </el-select>
            </label>
          </div>
        </el-collapse-item>

        <el-collapse-item name="crop">
          <template #title>
            <span class="step-number">02</span>
            <span class="step-title">Select Crop</span>
            <span class="step-summary">{{ crop || '—' }} · threshold {{ selectedCrop?.salinityThresholdRaw ?? '—' }} dS/m</span>
          </template>
          <div class="crop-row">
            <label>
              <span>Crop type</span>
              <el-select v-model="crop" filterable @change="onCropChange">
                <el-option
                  v-for="item in cropOptions"
                  :key="item.cropName"
                  :label="item.cropName"
                  :value="item.cropName"
                />
              </el-select>
            </label>
            <div class="threshold-card">
              <small>CROP SALINITY THRESHOLD</small>
              <strong>{{ cropThresholdLabel }} <span>dS/m</span></strong>
              <p>{{ selectedCrop?.saltTolerance || 'Tolerance info unavailable.' }}</p>
            </div>
          </div>
        </el-collapse-item>

        <el-collapse-item name="soil">
          <template #title>
            <span class="step-number">03</span>
            <span class="step-title">Define Soil Environment</span>
            <span class="step-summary">{{ soilType || '—' }} · pH {{ regionPhRange }}</span>
          </template>
          <div class="field-grid soil-grid">
            <label class="wide-field">
              <span>Soil type</span>
              <el-select v-model="soilType" @change="onSoilTypeChange">
                <el-option
                  v-for="item in soilTypes"
                  :key="item.soilTypeName"
                  :label="item.soilTypeName"
                  :value="item.soilTypeName"
                />
              </el-select>
            </label>

            <div class="parameter-card">
              <div class="parameter-head">
                <div>
                  <strong>Soil pH <span class="required-mark">*</span></strong>
                  <small>Required; defaulted from region soil profile if available</small>
                </div>
              </div>
              <div class="parameter-control">
                <el-input-number
                  v-model="ph"
                  :min="4"
                  :max="10"
                  :step="0.1"
                  :precision="1"
                  placeholder="e.g. 6.5"
                  controls-position="right"
                  style="width: 170px"
                />
              </div>
              <div class="range-labels"><span>Acidic 4.0</span><span>Neutral 7.0</span><span>Alkaline 10.0</span></div>
            </div>

            <div class="parameter-card">
              <div class="parameter-head">
                <div>
                  <strong>Soil salinity (% w/v) <span class="required-mark">*</span></strong>
                  <small>Salinity threshold · Unit: % (w/v) · Editable.</small>
                </div>
              </div>
              <div class="parameter-control">
                <el-input-number
                  v-model="salinity"
                  :min="0"
                  :max="100"
                  :step="0.01"
                  :precision="4"
                  placeholder="Enter % (w/v)"
                  controls-position="right"
                  style="width: 170px"
                />
              </div>
              <div class="range-labels"><span>Low</span><span>Moderate</span><span>High</span></div>
            </div>
          </div>
        </el-collapse-item>
      </el-collapse>

      <div class="generate-wrap">
        <button class="generate-button" type="button" :disabled="generating" @click="generateSyncom">
          <el-icon :class="{ spinning: generating }"><Setting /></el-icon>
          <span>{{ generating ? 'RUNNING GENETIC ALGORITHM...' : 'GENERATE SYNCOM' }}</span>
        </button>
        <p>Top 20 by TOPSIS closeness · NSGA-II (P up to 80, pC=0.85, pM=0.05) · Five-member community</p>
      </div>

      <section v-if="hasGenerated" class="results-section">
        <div class="result-heading">
          <div>
            <p>RECOMMENDATION COMPLETE</p>
            <h2>{{ finalCommunities.length ? 'Final Ranked Synthetic Communities' : 'Stage 2 Results · Metabolic Ranking Pending' }}</h2>
            <small>{{ locationLabel }} · mode {{ result.mode }}</small>
          </div>
          <div class="result-score">
            <small>{{ selectedCommunity ? 'Combined rank points' : 'Stage 2 only: minimum Ci' }}</small>
            <strong>{{ formatObjective(selectedCommunity ? selectedCommunity.combinedScore : selectedSolution?.f1) }}</strong>
            <span>{{ selectedCommunity ? `Both rankings: N = ${metabolicResult.rankedCount}` : 'Metabolic ranking not available' }}</span>
          </div>
        </div>

        <div class="metrics">
          <div><span>{{ result.totalStrains }}</span><small>Strains Evaluated</small></div>
          <div><span>{{ result.filteredStrains }}</span><small>Environment-Compatible Strains</small></div>
          <div><span>{{ result.candidateSize }}</span><small>Top-Ranked Strains</small></div>
          <div><span>{{ result.combinationsEvaluated?.toLocaleString() }}</span><small>SynCom Candidates</small></div>
        </div>

        <div v-if="finalCommunities.length" class="pareto-panel">
          <el-table class="final-communities-table" :data="finalCommunities" border stripe highlight-current-row :current-row-key="selectedCommunity?.solution.key"
            row-key="solution.key" max-height="430">
            <el-table-column prop="finalRank" label="Final rank" width="120" />
            <el-table-column label="Syncoms (number)" min-width="360"><template #default="{ row }">{{ row.solution.members.map(m => m.number).join(', ') }}</template></el-table-column>
            <el-table-column label="Details" width="120" align="center"><template #default="{ row }"><el-button link type="primary" @click.stop="chooseCommunity(row)">View</el-button></template></el-table-column>
          </el-table>

        </div>
        <section v-if="detailsVisible" ref="detailsEl" class="community-detail-section" aria-labelledby="community-detail-title">
          <header class="community-detail-heading">
            <div class="detail-title-group">
              <span class="detail-title-icon" aria-hidden="true"><el-icon><DataAnalysis /></el-icon></span>
              <h3 id="community-detail-title">Selected community details</h3>
            </div>
            <span v-if="selectedCommunity" class="selected-rank">Rank {{ selectedCommunity.finalRank }}</span>
          </header>
        <div class="strain-table">
          <div class="table-head">
            <span>Strain ID</span>
            <span>Genus / Species</span>
            <span>Primary function</span>
            <span>Ci</span>
          </div>
          <div v-for="item in syncomMembers" :key="item.id" class="table-row">
            <strong>{{ item.number }}</strong>
            <em>{{ item.scientificName }}</em>
            <span>{{ dominantFunction(item.pgprNormalized) }}</span>
            <span>{{ formatObjective(item.closeness) }}</span>
          </div>
          <div v-if="syncomMembers.length === 0" class="empty-result">
            {{ result.optimizationMessage }}
          </div>
        </div>

        <el-alert v-if="selectedSolution && !selectedCommunity" type="warning" :closable="false" show-icon
          title="MIP/MRO network and heatmaps are unavailable for this result"
          :description="`${metabolicResult?.message || 'No third-stage result was returned. Restart the backend and generate a new result.'} The charts below show stage-two functional differences only. See the excluded-pair list above.`"
          style="margin: 20px 0" />
        <section v-if="selectedCommunity" :key="selectedCommunity.solution.key" class="metabolic-details">
          <div class="metrics metabolic-metrics">
            <div><span>{{ selectedCommunity.edgeCount }} / 10</span><small>MIP-positive edges</small></div>
            <div><span>{{ formatObjective(selectedCommunity.density) }}</span><small>Network density</small></div>
            <div><span>{{ formatObjective(selectedCommunity.averageStrength) }}</span><small>Mean node strength</small></div>
            <div><span>{{ formatObjective(selectedCommunity.mipSum) }}</span><small>Total edge weight</small></div>
            <div><span>{{ formatObjective(selectedCommunity.mipSum) }} / {{ formatObjective(selectedCommunity.mroSum) }}</span><small>MIP sum / MRO sum</small></div>
          </div>
          <div class="taxonomy-legend"><span v-for="(color, genus) in selectedTaxonomyColors" :key="genus"><i :style="{ background: color }"></i>{{ genus }}</span></div>
          <div class="heatmap-grid">
            <div ref="mipHeatmapEl" class="metabolic-heatmap"></div>
            <div ref="mroHeatmapEl" class="metabolic-heatmap"></div>
          </div>


          <el-table :data="selectedCommunity.nodes" border size="small">
            <el-table-column prop="number" label="Strain number" />
            <el-table-column prop="scientificName" label="Scientific name" />
            <el-table-column label="Genus"><template #default="{ row }">{{ genusName(row) }}</template></el-table-column>
          </el-table>
        </section>
        <div v-if="selectedSolution" class="visual-grid">
          <article class="visual-card">
            <div class="visual-title">
              <div class="mini-icon"><el-icon><DataAnalysis /></el-icon></div>
              <div>
                <h3>Community Functional Traits</h3>
                <p>Mean normalized PGPR of the selected five strains</p>
              </div>
            </div>
            <div ref="radarEl" class="chart"></div>
            <section class="pgpr-details" aria-label="Normalized PGPR by strain">
              <h4>NORMALIZED PGPR (0-1)</h4>
              <el-table :data="syncomMembers" size="small">
                <el-table-column label="Strain" min-width="70">
                  <template #default="{ row }">{{ row.number || row.id }}</template>
                </el-table-column>
                <el-table-column v-for="(label, key) in pgprLabel" :key="key" :label="label" min-width="62" align="right">
                  <template #default="{ row }">{{ formatPgpr(row.pgprNormalized?.[key]) }}</template>
                </el-table-column>
              </el-table>
            </section>
            <div class="chart-note">
              <el-icon><Check /></el-icon>
              Descriptive profile only; this chart is not a coverage objective or a predicted mixed-culture yield.
            </div>
          </article>

          <article class="visual-card">
            <div class="visual-title">
              <div class="mini-icon"><el-icon><MagicStick /></el-icon></div>
              <div>
                <h3>{{ selectedCommunity ? 'MIP-weighted Metabolic Network' : 'Pairwise Functional Differences (Stage 2)' }}</h3>
                <p>
                  {{ selectedCommunity ? 'Stored database MIP/MRO values; score-specific medium metadata is not available.' : `Stage-two functional distances. Screening target: pH ${result.effectivePh ?? '—'}, salinity ${result.effectiveSalinity ?? '—'} % (w/v).` }}
                </p>
              </div>
            </div>
            <div ref="networkEl" class="chart"></div>
            <section v-if="selectedCommunity" class="node-strength-details" aria-label="Node strength by strain">
              <h4>NODE STRENGTH (MIP SUM)</h4>
              <el-table :data="selectedCommunity.nodes" size="small">
                <el-table-column prop="number" label="Strain number" min-width="110" />
                <el-table-column prop="strength" label="Node strength (MIP sum)" min-width="190" sortable>
                  <template #default="{ row }">{{ formatObjective(row.strength) }}</template>
                </el-table-column>
              </el-table>
            </section>
            <p class="chart-note">{{ selectedCommunity ? 'Colored edges: MIP > 0; white edges: missing MIP or MRO; width: MIP; node size: strength; color: genus. Model-derived potential, not experimentally verified interactions.' : 'Thicker edges indicate larger Bray-Curtis distance, not verified synergy or competition.' }}</p>
          </article>

        </div>

        <div class="method-note">
          <el-icon><ArrowDown /></el-icon>
          <div>
            <strong>How this recommendation was selected</strong>
            <p>
              NSGA-II maximizes minimum Ci (F1), mean Bray-Curtis distance (F2), and mean generalized
              Jaccard distance (F3). Selection uses Pareto rank and crowding distance, with two-point
              crossover and one selected/unselected swap per mutation event. Every community contains five distinct strains.
              Complete nonnegative PGPR data are required. Constant columns are omitted; two zero vectors have distance zero.
              Pools with at most 80 combinations use exact enumeration. Larger pools run 500 generations.
              The final survivor cohort is then evaluated using all ten database MIP/MRO pairs per community.
              Missing scores count as zero in both rankings, which use the same N; invalid identities or scores are excluded.
              Metabolic rank is determined directly by MIP sum descending; MRO is shown for reference only.
              Genetic and metabolic scoring ranks use average ranks for ties; their rank points are added for the final ordering.
              Final ranks are consecutive integers from 1 to N. Equal total points are ordered by metabolic rank,
              then genetic order, then community key.
              These are environmental and functional proxies, not survival probabilities or experimentally verified interactions.
            </p>
          </div>
        </div>
        </section>
      </section>
    </section>
  </div>
</template>

<style scoped>

.heatmap-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
.metabolic-heatmap { height: 430px; min-width: 0; }
.taxonomy-legend { display: flex; flex-wrap: wrap; gap: 16px; margin: 18px 0; }
.taxonomy-legend span { display: inline-flex; align-items: center; gap: 6px; }
.taxonomy-legend i { display: inline-block; width: 15px; height: 15px; }
.metabolic-details { margin: 24px 0; padding: 18px; background: #fff; border: 1px solid #dce5e4; border-radius: 14px; }
.metrics.metabolic-metrics { grid-template-columns: repeat(5, minmax(140px, 1fr)); overflow-x: auto; }
.metrics.metabolic-metrics > div { border-right: 1px solid var(--line); border-bottom: 0; }
.metrics.metabolic-metrics > div:last-child { border-right: 0; }
@media (max-width: 850px) { .heatmap-grid { grid-template-columns: 1fr; } }

.community-detail-section { margin-top: 28px; scroll-margin-top: 24px; }
.community-detail-heading { display: flex; align-items: center; justify-content: space-between; gap: 16px; padding: 20px 22px; border: 1px solid #dce5e4; border-radius: 12px; background: #fff; }
.detail-title-group { display: flex; align-items: center; gap: 12px; min-width: 0; }
.detail-title-icon { display: flex; align-items: center; justify-content: center; width: 38px; height: 38px; flex-shrink: 0; border-radius: 10px; background: #edf5f2; color: #347d76; font-size: 21px; }
.community-detail-heading h3 { margin: 0; font-size: clamp(17px, 2vw, 21px); font-weight: 600; line-height: 1.4; color: #20363b; }
.selected-rank { flex-shrink: 0; padding: 5px 12px; border: 1px solid #dce5e4; border-radius: 20px; font-size: 12px; color: #52716b; }
.final-communities-table :deep(.cell) { white-space: nowrap; padding: 0 20px; }
.pareto-panel { margin: 20px 0; padding: 18px; background: #f1f7f5; border-radius: 12px; line-height: 1.7; }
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

.parameter-head .required-mark {
  color: #c0392b;
  font-weight: 800;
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
  grid-column: 2;
  grid-row: 1 / span 2;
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

.result-heading small {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #b6d6d2;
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
  grid-template-columns: 0.7fr 2fr 1.5fr 0.7fr;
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
  display: grid;
  grid-template-rows: 48px 420px auto 1fr;
  gap: 12px;
  min-width: 0;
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
  height: 420px;
}

.pgpr-details,
.node-strength-details {
  min-width: 0;
  border: 1px solid #d8e0e1;
  border-radius: 7px;
  overflow: hidden;
}

.pgpr-details h4,
.node-strength-details h4 {
  margin: 0;
  padding: 12px;
  font-size: 12px;
  letter-spacing: 0.06em;
  color: #425554;
  background: #edf2f2;
}

.pgpr-details :deep(.el-table__cell),
.node-strength-details :deep(.el-table__cell) {
  height: 36px;
  padding: 4px 0;
  font-size: 12px;
  font-variant-numeric: tabular-nums;
}

.pgpr-details :deep(.cell),
.node-strength-details :deep(.cell) {
  padding: 0 8px;
  white-space: nowrap;
}

.chart-note {
  grid-row: 4;
  margin: 0;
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
  flex-wrap: wrap;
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
.network-legend .neutral { border-color: #a7aeb0; border-top-style: dotted; }
.network-legend .competitive { border-color: #d08a38; border-top-style: dashed; }
.network-legend .antagonistic { border-color: #c0553f; border-top-width: 3px; }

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
  .visual-grid {
    grid-template-columns: 1fr;
  }

  .table-head,
  .table-row {
    grid-template-columns: 0.8fr 2fr 0.8fr;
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
    grid-template-columns: 0.8fr 2fr;
  }

  .table-head span:nth-child(4),
  .table-row > span:nth-child(4) {
    display: none;
  }

  .visual-card {
    grid-template-rows: auto 300px auto auto;
  }

  .chart {
    height: 300px;
  }
}
</style>

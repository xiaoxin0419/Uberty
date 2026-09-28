<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { genusName, genusPalette, metabolicNetworkOptions, metabolicHeatmapOptions } from './metabolicCharts.mjs'
import {
  ArrowDown,
  Check,
  DataAnalysis,
  MagicStick,
  Search,
  Setting
} from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  fetchCitiesApi,
  fetchSoilTypesApi,
  fetchSyncomMetaApi,
  recommendSyncomApi
} from '@/api/syncom'
import { searchStrainsApi } from '@/api/strain'

const query = ref('')
const selectedFunctionTargets = ref([])
const strainMatches = ref([])
const searchLoading = ref(false)
const searchDropdownOpen = ref(false)
const searchHasRun = ref(false)
const province = ref('')
const city = ref('')
const soilType = ref('')
const crop = ref('')
const ph = ref(null)
const salinity = ref(null)
const generating = ref(false)
const hasGenerated = ref(false)
const result = ref(null)
const activePanels = ref(['location', 'soil', 'crop'])
const radarEl = ref()
const networkEl = ref()
const mipHeatmapEl = ref()
const mroHeatmapEl = ref()
let mipHeatmapChart
let mroHeatmapChart
let radarChart
let networkChart

const nodeColors = ['#2d7580', '#4e998b', '#b8756a', '#8e708e', '#b45f5c']

const FUNCTION_TARGETS = [
  { key: 'nitrogenFixation', label: '固氮', description: 'Nitrogen fixation', aliases: ['固氮', 'nitrogen fixation', 'nf'] },
  { key: 'phosphateSolubilization', label: '解磷', description: 'Phosphate solubilization', aliases: ['解磷', 'phosphate solubilization', 'ps'] },
  { key: 'iaa', label: 'IAA', description: 'IAA production', aliases: ['iaa'] },
  { key: 'eps', label: 'EPS', description: 'EPS production', aliases: ['eps'] },
  { key: 'acc', label: 'ACC', description: 'ACC deaminase', aliases: ['acc', 'acc deaminase'] }
]
let searchDebounceTimer
let searchBlurTimer
let latestSearchRequest = 0
let suppressNextQueryWatch = false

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

const normalizedQuery = computed(() => query.value.trim().toLowerCase())
const matchingFunctionTargets = computed(() => {
  const keyword = normalizedQuery.value
  if (!keyword) return []
  return FUNCTION_TARGETS.filter((target) =>
    target.aliases.some((alias) => alias.includes(keyword) || keyword === alias)
  )
})
const showSearchDropdown = computed(() =>
  searchDropdownOpen.value && Boolean(normalizedQuery.value) && (
    searchLoading.value
    || searchHasRun.value
    || matchingFunctionTargets.value.length > 0
  )
)

const exactFunctionTarget = (keyword) => FUNCTION_TARGETS.find((target) =>
  target.aliases.includes(keyword.trim().toLowerCase())
)

const addFunctionTarget = (target) => {
  if (!selectedFunctionTargets.value.some((item) => item.key === target.key)) {
    selectedFunctionTargets.value.push(target)
  }
  query.value = ''
  strainMatches.value = []
  searchDropdownOpen.value = false
  searchHasRun.value = false
}

const removeFunctionTarget = (key) => {
  selectedFunctionTargets.value = selectedFunctionTargets.value.filter((item) => item.key !== key)
}

const runStrainSearch = async () => {
  const keyword = query.value.trim()
  if (!keyword) {
    strainMatches.value = []
    searchHasRun.value = false
    return
  }

  const currentRanking = result.value?.ranking || []
  if (currentRanking.length) {
    const normalized = keyword.toLowerCase()
    strainMatches.value = currentRanking.filter((item) =>
      [item.number, item.scientificName, item.genus, item.species]
        .some((value) => String(value || '').toLowerCase().includes(normalized))
    ).slice(0, 8)
    searchLoading.value = false
    searchHasRun.value = true
    searchDropdownOpen.value = true
    return
  }

  const requestId = ++latestSearchRequest
  searchLoading.value = true
  searchDropdownOpen.value = true
  try {
    const res = await searchStrainsApi(keyword)
    if (requestId !== latestSearchRequest) return
    strainMatches.value = res?.code ? (res.data?.rows || []) : []
    searchHasRun.value = true
  } catch (err) {
    if (requestId === latestSearchRequest) {
      strainMatches.value = []
      searchHasRun.value = true
    }
    console.error('[syncom] strain search failed', err)
  } finally {
    if (requestId === latestSearchRequest) searchLoading.value = false
  }
}

const selectStrainMatch = (strain) => {
  suppressNextQueryWatch = true
  query.value = strain.scientificName || strain.number || ''
  strainMatches.value = []
  searchDropdownOpen.value = false
  searchHasRun.value = false
}

const submitDesignSearch = async () => {
  const target = exactFunctionTarget(query.value)
  if (target) {
    addFunctionTarget(target)
    return
  }

  if (!query.value.trim() && selectedFunctionTargets.value.length) {
    if (!hasGenerated.value || !result.value?.ranking) {
      ElMessage.warning('请先生成 SynCom，再按功能目标筛选环境适配后的菌株')
      return
    }

    await nextTick()
    document.querySelector('.ranking-block')?.scrollIntoView({
      behavior: 'smooth',
      block: 'start'
    })
    if (rankingStrains.value.length) {
      ElMessage.success(`已筛选出 ${rankingStrains.value.length} 株符合全部功能目标的前25%菌株`)
    } else {
      ElMessage.warning('当前候选池中没有同时符合全部功能目标的前25%菌株')
    }
    return
  }

  if (!query.value.trim()) {
    ElMessage.warning('请输入菌株名称、编号，或先添加功能目标')
    return
  }
  await runStrainSearch()
}

const openSearchDropdown = () => {
  clearTimeout(searchBlurTimer)
  if (normalizedQuery.value) searchDropdownOpen.value = true
}

const closeSearchDropdown = () => {
  searchBlurTimer = setTimeout(() => {
    searchDropdownOpen.value = false
  }, 150)
}

watch(query, (value) => {
  clearTimeout(searchDebounceTimer)
  if (suppressNextQueryWatch) {
    suppressNextQueryWatch = false
    return
  }
  const keyword = value.trim()
  if (!keyword) {
    latestSearchRequest++
    strainMatches.value = []
    searchLoading.value = false
    searchHasRun.value = false
    searchDropdownOpen.value = false
    return
  }

  searchDropdownOpen.value = true
  searchHasRun.value = false
  searchDebounceTimer = setTimeout(runStrainSearch, 300)
})

const rankingStrains = computed(() => {
  const keyword = query.value.trim().toLowerCase()
  const list = result.value?.ranking || []
  if (keyword) {
    return list.filter((item) =>
      [item.number, item.scientificName, item.genus, item.species]
        .some((value) => String(value || '').toLowerCase().includes(keyword))
    )
  }
  if (!selectedFunctionTargets.value.length) return list
  return list.filter((item) => selectedFunctionTargets.value.every((target) =>
    Number(item.pgprDetail?.[target.key]) === 20
  ))
})
const selectedSolutionIndex = ref(0)
const metabolicResult = computed(() => result.value?.metabolicRanking)
const finalCommunities = computed(() => metabolicResult.value?.topCommunities || [])
const selectedCommunity = computed(() => finalCommunities.value[selectedSolutionIndex.value])
const displayedSolutions = computed(() => finalCommunities.value.length
  ? finalCommunities.value.map(c => c.solution) : (result.value?.paretoSolutions || []))
const selectedSolution = computed(() => displayedSolutions.value[selectedSolutionIndex.value])
const taxonomyColors = computed(() => genusPalette(finalCommunities.value))
const chooseCommunity = async row => {
  selectedSolutionIndex.value = finalCommunities.value.findIndex(c => c.solution.key === row.solution.key)
  await selectSolution()
}
const syncomMembers = computed(() => selectedSolution.value?.members || [])
const pairwise = computed(() => selectedSolution.value?.pairwise || [])
const formatObjective = value => value == null ? '--' : Number(value).toFixed(4)
const selectSolution = async () => { await nextTick(); renderCharts() }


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

// Crop thresholds are conductivity references, not soil concentrations.
const onCropChange = () => {
  if (selectedCrop.value) {
    ElMessage.info('Crop threshold is in dS/m for reference. Enter soil salinity separately in % (w/v).')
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
const pgprSummary = (detail) => {
  if (!detail) return '-'
  return Object.entries(pgprLabel)
    .map(([k, l]) => `${l}: ${Number(detail[k] ?? 0).toFixed(3)}`)
    .join(' · ')
}

const renderCharts = () => {
  radarChart?.dispose()
  networkChart?.dispose()
  mipHeatmapChart?.dispose()
  mroHeatmapChart?.dispose()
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
      renderCharts()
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
  clearTimeout(searchDebounceTimer)
  clearTimeout(searchBlurTimer)
  window.removeEventListener('resize', resizeCharts)
  radarChart?.dispose()
  networkChart?.dispose()
  mipHeatmapChart?.dispose()
  mroHeatmapChart?.dispose()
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
          <span>Environment-based strain selection and intelligent community assembly</span>
        </div>
      </header>

      <div class="search-row">
        <label for="microbe-search">Microbe Design Search</label>
        <div class="search-control">
          <div class="search-box">
            <input
              id="microbe-search"
              v-model="query"
              type="search"
              autocomplete="off"
              placeholder="Search strain names, numbers, or NF / PS / IAA / EPS / ACC..."
              @focus="openSearchDropdown"
              @blur="closeSearchDropdown"
              @keyup.enter.prevent="submitDesignSearch"
              @keyup.esc="searchDropdownOpen = false"
            />
            <button type="button" aria-label="Search" :disabled="searchLoading" @click="submitDesignSearch">
              <el-icon><Search /></el-icon>
            </button>
          </div>

          <div v-if="showSearchDropdown" class="search-suggestions">
            <div v-if="matchingFunctionTargets.length" class="suggestion-group">
              <strong>功能目标</strong>
              <button
                v-for="target in matchingFunctionTargets"
                :key="target.key"
                type="button"
                class="suggestion-item"
                @mousedown.prevent="addFunctionTarget(target)"
              >
                <span>{{ target.label }}</span>
                <small>{{ target.description }}</small>
              </button>
            </div>

            <div class="suggestion-group">
              <strong>匹配菌株</strong>
              <div v-if="searchLoading" class="search-state">正在搜索...</div>
              <template v-else>
                <button
                  v-for="strain in strainMatches"
                  :key="strain.id"
                  type="button"
                  class="suggestion-item strain-suggestion"
                  @mousedown.prevent="selectStrainMatch(strain)"
                >
                  <span>{{ strain.scientificName || strain.number || '-' }}</span>
                  <small>
                    编号 {{ strain.number || '-' }}
                    <template v-if="strain.strainNumber"> · {{ strain.strainNumber }}</template>
                  </small>
                </button>
                <div v-if="searchHasRun && strainMatches.length === 0" class="search-state">
                  未找到匹配菌株
                </div>
              </template>
            </div>
          </div>

          <div v-if="selectedFunctionTargets.length" class="function-targets">
            <span>功能目标</span>
            <el-tag
              v-for="target in selectedFunctionTargets"
              :key="target.key"
              closable
              effect="plain"
              type="success"
              @close="removeFunctionTarget(target.key)"
            >
              {{ target.label }} · {{ target.description }} · 前25%
            </el-tag>
          </div>
        </div>
      </div>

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

        <el-collapse-item name="soil">
          <template #title>
            <span class="step-number">02</span>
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
                  <small>Required; 1% (w/v) = 10 g/L. Crop dS/m is reference only.</small>
                </div>
              </div>
              <div class="parameter-control">
                <el-input-number
                  v-model="salinity"
                  :min="0"
                  :max="100"
                  :step="0.1"
                  :precision="2"
                  placeholder="No salinity"
                  controls-position="right"
                  style="width: 170px"
                />
              </div>
              <div class="range-labels"><span>Low</span><span>Moderate</span><span>High</span></div>
            </div>
          </div>
        </el-collapse-item>

        <el-collapse-item name="crop">
          <template #title>
            <span class="step-number">03</span>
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
              <strong>{{ selectedCrop?.salinityThresholdRaw ?? '--' }} <span>dS/m</span></strong>
              <p>{{ selectedCrop?.saltTolerance || 'Tolerance info unavailable.' }}</p>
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
          <div><span>{{ result.totalStrains }}</span><small>Modeled strains</small></div>
          <div><span>{{ result.filteredStrains }}</span><small>Survive environment filter</small></div>
          <div><span>{{ result.candidateSize }}</span><small>Top20 strains (before PGPR checks)</small></div>
          <div><span>{{ result.combinationsEvaluated?.toLocaleString() }}</span><small>Unique communities evaluated</small></div>
        </div>

        <div class="ga-banner">
          <div class="ga-item">
            <small>GENERATIONS</small>
            <strong>{{ result.generations }}<span> / {{ result.maxGenerations }}</span></strong>
          </div>
          <div class="ga-item">
            <small>POPULATION P</small>
            <strong>{{ result.populationSize }}</strong>
          </div>
          <div class="ga-item">
            <small>CROSSOVER pC</small>
            <strong>{{ result.crossoverRate }}</strong>
          </div>
          <div class="ga-item">
            <small>MUTATION pM</small>
            <strong>{{ result.mutationRate }}</strong>
          </div>
          <div class="ga-item ga-status">
            <small>METHOD</small>
            <strong>{{ result.optimizationStatus === 'EXACT_SMALL_POOL' ? 'EXACT ENUMERATION' : result.optimizationStatus === 'INSUFFICIENT_DATA' ? 'INSUFFICIENT DATA' : 'NSGA-II' }}</strong>
          </div>
        </div>

        <div v-if="finalCommunities.length" class="pareto-panel">
          <el-table :data="finalCommunities" border stripe highlight-current-row :current-row-key="selectedCommunity?.solution.key"
            row-key="solution.key" @row-click="chooseCommunity" style="cursor: pointer" max-height="430">
            <el-table-column prop="finalRank" label="Final rank" width="90" />
            <el-table-column label="Members (number)" min-width="190"><template #default="{ row }">{{ row.solution.members.map(m => m.number).join(', ') }}</template></el-table-column>
            <el-table-column prop="geneticRank" label="GA rank" width="85" />
            <el-table-column label="MIP sum" width="100"><template #default="{ row }">{{ formatObjective(row.mipSum) }}</template></el-table-column>
            <el-table-column label="MRO sum" width="100"><template #default="{ row }">{{ formatObjective(row.mroSum) }}</template></el-table-column>
            <el-table-column prop="metabolicRank" label="Metabolic rank" width="120" />
            <el-table-column prop="combinedScore" label="Combined points" width="135" />
            <el-table-column label="Details" width="100"><template #default="{ row }"><el-button link type="primary" @click.stop="chooseCommunity(row)">View</el-button></template></el-table-column>
          </el-table>

        </div>
        <div v-if="displayedSolutions.length" class="pareto-panel">
          <h3>{{ finalCommunities.length ? 'Selected community details' : 'Stage 2 alternatives (not final recommendations)' }}</h3>

          <div class="community-controls">
          <el-select v-model="selectedSolutionIndex" @change="selectSolution" class="community-selector">
            <el-option v-for="(solution, index) in displayedSolutions" :key="solution.key" :value="index"
              :label="`Plan ${index + 1}: F1 ${formatObjective(solution.f1)} / F2 ${formatObjective(solution.f2)} / F3 ${formatObjective(solution.f3)}`" />
          </el-select>
            <el-popover v-if="selectedCommunity" trigger="click" placement="bottom-start" :width="480"
              :popper-style="{ maxWidth: 'calc(100vw - 32px)' }">
              <template #reference>
                <el-button link type="primary">Notes &amp; Details</el-button>
              </template>
              <div class="community-notes">
          <p v-if="selectedCommunity">Selected rank {{ selectedCommunity.finalRank }}:
            genetic points {{ selectedCommunity.geneticRankPoints }} + metabolic points {{ selectedCommunity.metabolicRankPoints }}
            = {{ selectedCommunity.combinedScore }}.
            Metabolic inputs: MIP rank {{ selectedCommunity.mipRank }}; MRO rank {{ selectedCommunity.mroRank }}.</p>
          <p v-if="selectedCommunity.missingPairCount">{{ selectedCommunity.missingPairCount }} / 10 pairs contain missing scores. Missing values count as 0 for ranking; missing MRO can improve the rank. White network lines and pale heatmap cells (0*) indicate missing data, not measured zeros.</p>
          <p>Both heatmaps use the same genus-sorted order, with no clustering. Diagonals are not scored. MIP colors share one scale across all displayed communities; MRO uses 0-1.</p>
              </div>
            </el-popover>
          </div>
          <div class="metrics">
            <div><span>{{ formatObjective(selectedSolution?.f1) }}</span><small>F1: minimum Ci</small></div>
            <div><span>{{ formatObjective(selectedSolution?.f2) }}</span><small>F2: mean Bray-Curtis</small></div>
            <div><span>{{ formatObjective(selectedSolution?.f3) }}</span><small>F3: mean Jaccard distance</small></div>
            <div><span>{{ selectedCommunity?.geneticFront ?? '--' }}</span><small>Pareto layer in shared cohort</small></div>
          </div>
        </div>
        <div class="strain-table">
          <div class="table-head">
            <span>Strain ID</span>
            <span>Genus / Species</span>
            <span>Primary function</span>
            <span>Ci</span>
            <span>Normalized PGPR (0-1)</span>
          </div>
          <div v-for="item in syncomMembers" :key="item.id" class="table-row">
            <strong>{{ item.number }}</strong>
            <em>{{ item.scientificName }}</em>
            <span>{{ dominantFunction(item.pgprNormalized) }}</span>
            <span>{{ formatObjective(item.closeness) }}</span>
            <span class="pgpr-summary">{{ pgprSummary(item.pgprNormalized) }}</span>
          </div>
          <div v-if="syncomMembers.length === 0" class="empty-result">
            {{ result.optimizationMessage }}
          </div>
        </div>

        <div class="ranking-block">
          <div class="ranking-title">
            <strong>Strain ranking</strong>
            <small>
              Gaussian EWM-TOPSIS: ranked by Ci (0-1); PGPR does not affect Top 20.
              Weights: pH {{ ((result.environmentWeights?.ph ?? 0) * 100).toFixed(2) }}%,
              salinity {{ ((result.environmentWeights?.salinity ?? 0) * 100).toFixed(2) }}%
            </small>
          </div>
          <el-table
            :data="rankingStrains"
            size="small"
            border
            max-height="420"
            empty-text="No strains matched your query"
          >
            <el-table-column type="index" label="#" width="52" />
            <el-table-column prop="number" label="Strain ID" width="130" />
            <el-table-column prop="scientificName" label="Scientific name" min-width="220" />
            <el-table-column label="pH membership" width="130" align="center">
              <template #default="{ row }">{{ Number(row.phMembership).toFixed(4) }}</template>
            </el-table-column>
            <el-table-column label="Salinity membership" width="155" align="center">
              <template #default="{ row }">{{ Number(row.salinityMembership).toFixed(4) }}</template>
            </el-table-column>
            <el-table-column prop="closeness" label="Ci" width="100" align="center" sortable>
              <template #default="{ row }">{{ Number(row.closeness).toFixed(4) }}</template>
            </el-table-column>
            <el-table-column label="PGPR" width="70" align="center">
              <template #default="{ row }">{{ row.pgprScore }}</template>
            </el-table-column>
          </el-table>
        </div>

        <el-alert v-if="selectedSolution && !selectedCommunity" type="warning" :closable="false" show-icon
          title="MIP/MRO network and heatmaps are unavailable for this result"
          :description="`${metabolicResult?.message || 'No third-stage result was returned. Restart the backend and generate a new result.'} The charts below show stage-two functional differences only. See the excluded-pair list above.`"
          style="margin: 20px 0" />
        <el-table v-if="pairwise.length" :data="pairwise" border size="small" style="margin: 20px 0">
          <el-table-column prop="strainANumber" label="Strain A" />
          <el-table-column prop="strainBNumber" label="Strain B" />
          <el-table-column label="Bray-Curtis"><template #default="{ row }">{{ formatObjective(row.brayCurtis) }}</template></el-table-column>
          <el-table-column label="Jaccard distance"><template #default="{ row }">{{ formatObjective(row.jaccardDistance) }}</template></el-table-column>
        </el-table>
        <section v-if="selectedCommunity" class="metabolic-details">
          <div class="metrics">
            <div><span>{{ selectedCommunity.edgeCount }} / 10</span><small>MIP-positive edges</small></div>
            <div><span>{{ formatObjective(selectedCommunity.density) }}</span><small>Network density</small></div>
            <div><span>{{ formatObjective(selectedCommunity.averageStrength) }}</span><small>Mean node strength</small></div>
            <div><span>{{ formatObjective(selectedCommunity.mipSum) }}</span><small>Total edge weight</small></div>
          </div>
          <div class="taxonomy-legend"><span v-for="(color, genus) in taxonomyColors" :key="genus"><i :style="{ background: color }"></i>{{ genus }}</span></div>
          <div class="heatmap-grid">
            <div ref="mipHeatmapEl" class="metabolic-heatmap"></div>
            <div ref="mroHeatmapEl" class="metabolic-heatmap"></div>
          </div>


          <el-table :data="selectedCommunity.nodes" border size="small">
            <el-table-column prop="number" label="Strain number" />
            <el-table-column prop="scientificName" label="Scientific name" />
            <el-table-column label="Genus"><template #default="{ row }">{{ genusName(row) }}</template></el-table-column>
            <el-table-column prop="strength" label="Node strength" sortable><template #default="{ row }">{{ formatObjective(row.strength) }}</template></el-table-column>
          </el-table>
          <el-table :data="selectedCommunity.pairs" border size="small" style="margin-top: 16px">
            <el-table-column prop="numberA" label="Strain A (number)" />
            <el-table-column prop="numberB" label="Strain B (number)" />
            <el-table-column label="MIP"><template #default="{ row }">{{ row.mipMissing ? "0* (missing)" : formatObjective(row.mip) }}</template></el-table-column>
            <el-table-column label="MRO"><template #default="{ row }">{{ row.mroMissing ? "0* (missing)" : formatObjective(row.mro) }}</template></el-table-column>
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
              MIP sum is ranked descending and MRO sum ascending; their rank points determine metabolic rank.
              Genetic and metabolic rank points are added for the final ordering. Equal values share average ranks.
              These are environmental and functional proxies, not survival probabilities or experimentally verified interactions.
            </p>
          </div>
        </div>
      </section>
    </section>
  </div>
</template>

<style scoped>
.community-controls { display: flex; align-items: center; flex-wrap: wrap; gap: 12px 20px; }
.community-selector { flex: 0 1 650px; min-width: 0; width: 100%; }
.community-notes { line-height: 1.7; overflow-wrap: anywhere; }
.community-notes p { margin: 0 0 12px; }
.community-notes p:last-child { margin-bottom: 0; }

.heatmap-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px; }
.metabolic-heatmap { height: 430px; min-width: 0; }
.taxonomy-legend { display: flex; flex-wrap: wrap; gap: 16px; margin: 18px 0; }
.taxonomy-legend span { display: inline-flex; align-items: center; gap: 6px; }
.taxonomy-legend i { display: inline-block; width: 15px; height: 15px; }
.metabolic-details { margin: 24px 0; padding: 18px; background: #fff; border: 1px solid #dce5e4; border-radius: 14px; }
@media (max-width: 850px) { .heatmap-grid { grid-template-columns: 1fr; } }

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

.search-control {
  position: relative;
  min-width: 0;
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

.search-box button:disabled {
  cursor: wait;
  opacity: 0.7;
}

.search-box .el-icon {
  font-size: 21px;
}

.search-suggestions {
  position: absolute;
  z-index: 20;
  top: 54px;
  right: 0;
  left: 0;
  max-height: 360px;
  padding: 8px;
  overflow-y: auto;
  border: 1px solid #d2dddd;
  border-radius: 11px;
  background: #fff;
  box-shadow: 0 16px 38px rgba(35, 62, 67, 0.16);
}

.suggestion-group + .suggestion-group {
  padding-top: 8px;
  margin-top: 8px;
  border-top: 1px solid #e6ecec;
}

.suggestion-group > strong {
  display: block;
  padding: 5px 10px;
  font-size: 10px;
  letter-spacing: 0.08em;
  color: #778789;
}

.suggestion-item {
  display: flex;
  width: 100%;
  padding: 9px 10px;
  border: 0;
  border-radius: 7px;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  color: var(--ink);
  background: transparent;
  text-align: left;
  text-decoration: none;
  cursor: pointer;
}

.suggestion-item:hover,
.suggestion-item:focus-visible {
  background: #eef6f4;
}

.suggestion-item span {
  min-width: 0;
  overflow: hidden;
  font-size: 13px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.suggestion-item small {
  flex: 0 0 auto;
  font-size: 11px;
  color: #718184;
}

.search-state {
  padding: 14px 10px;
  font-size: 12px;
  color: #7b898b;
  text-align: center;
}

.function-targets {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-top: 9px;
}

.function-targets > span {
  font-size: 11px;
  font-weight: 700;
  color: #607376;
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

.ga-banner {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  margin-top: 10px;
  overflow: hidden;
  border: 1px solid var(--line);
  border-radius: 9px;
  background: #fff;
  box-shadow: 0 4px 14px rgba(36, 61, 67, 0.045);
}

.ga-item {
  padding: 11px 15px;
  border-right: 1px solid var(--line);
  text-align: center;
}

.ga-item:last-child {
  border-right: 0;
}

.ga-item small {
  display: block;
  margin-bottom: 3px;
  font-size: 8px;
  font-weight: 800;
  letter-spacing: 0.12em;
  color: #7c898c;
}

.ga-item strong {
  font-size: 15px;
  color: #2c706a;
}

.ga-item strong span {
  font-size: 10px;
  font-weight: 500;
  color: #8a979a;
}

.ga-status.ok strong {
  color: #2e7d53;
}

.ga-status.warn strong {
  color: #c98b2a;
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

.pgpr-summary {
  font-size: 10px;
  letter-spacing: 0.02em;
  color: #5a6a6e;
}

.ranking-block {
  margin-top: 13px;
}

.ranking-title {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 12px 16px;
  border: 1px solid #d8e0e1;
  border-radius: 10px 10px 0 0;
  background: #fff;
}

.ranking-title strong {
  font-size: 14px;
}

.ranking-title small {
  font-size: 10px;
  color: #7d898c;
}

.ranking-block :deep(.el-table) {
  border-radius: 0 0 10px 10px;
}

.ranking-block :deep(.el-table th.el-table__cell) {
  font-size: 10px;
  letter-spacing: 0.05em;
  color: #617175;
  text-transform: uppercase;
  background: #edf2f2;
}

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

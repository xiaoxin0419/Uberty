<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, ArrowUp, Search, RefreshRight, Filter } from '@element-plus/icons-vue'
import { exportStrainsApi, isolationSourceOptionsApi, queryPageApi } from '@/api/strain'
import { hasDetailValue } from './detailValue'

const route = useRoute()
const exporting = ref(false)
const exportExcel = async () => {
  if (exporting.value) return
  exporting.value = true
  try {
    const blob = await exportStrainsApi(getFilterParams())
    if (!blob.size || !blob.type.includes('spreadsheetml')) {
      throw new Error('The server did not return an Excel file')
    }
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = 'uberty-strains.xlsx'
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 60000)
  } catch {
    ElMessage.error('Excel export failed. Please try again or check the backend service.')
  } finally {
    exporting.value = false
  }
}
const loading = ref(false)
const showAdvanced = ref(false)
const dialogVisible = ref(false)
const currentStrain = ref({})
const rows = ref([])
const pagination = reactive({ page: 1, pageSize: 10, total: 0 })
const filters = reactive({
  scientificName: '',
  strainNumber: '',
  strainId: '',
  domain: '',
  phylum: '',
  classField: '',
  order: '',
  family: '',
  genus: '',
  species: '',
  isolationSourceLevel1: '',
  isolationSourceLevel2: '',
  isolationSourceLevel3: ''
})

// Search and export share the same normalized criteria; pagination is separate.
const getFilterParams = () => Object.fromEntries(
  Object.entries(filters)
    .map(([key, value]) => [key, value.trim()])
    .filter(([, value]) => value)
)

const advancedFields = [
  ['domain', 'Domain'],
  ['phylum', 'Phylum'],
  ['classField', 'Class'],
  ['order', 'Order'],
  ['family', 'Family'],
  ['genus', 'Genus'],
  ['species', 'Species']
]

const isolationOptions = ref({ level1: [], level2: [], level3: [] })
const isolationLoading = ref(false)
let isolationRequest = 0

const refreshIsolationOptions = async (allowCompletion = true) => {
  const requestId = ++isolationRequest
  isolationLoading.value = true
  try {
    const response = await isolationSourceOptionsApi({
      level1: filters.isolationSourceLevel1,
      level2: filters.isolationSourceLevel2,
      level3: filters.isolationSourceLevel3
    })
    if (requestId !== isolationRequest) return
    const data = response?.data
    if (!response?.code || ![1, 2, 3].every(level => Array.isArray(data?.[`level${level}`]))) {
      throw new Error('Invalid isolation source response. Please restart the backend and retry.')
    }
    isolationOptions.value = data
    const unique = data.uniqueSource
    if (allowCompletion && data.matchedCount === 1 && unique) {
      let changed = false
      for (const level of [1, 2, 3]) {
        const field = `isolationSourceLevel${level}`
        if (!filters[field] && unique[`level${level}`]) {
          filters[field] = unique[`level${level}`]
          changed = true
        }
      }
      if (changed) await refreshIsolationOptions(false)
    }
  } catch (error) {
    if (requestId === isolationRequest) {
      isolationOptions.value = { level1: [], level2: [], level3: [] }
      ElMessage.error(error.message || 'Failed to load isolation sources. Please try again.')
    }
  } finally {
    if (requestId === isolationRequest) isolationLoading.value = false
  }
}

// Clearing broadens the choices without immediately restoring the cleared value.
const onIsolationChange = (value) => refreshIsolationOptions(Boolean(value))
const onIsolationVisibleChange = (visible) => {
  if (visible && !isolationLoading.value) refreshIsolationOptions(false)
}

const detailItems = computed(() => [
  ['Strain ID', currentStrain.value.number],
  ['Scientific name', currentStrain.value.scientificName],
  ['Full scientific name', currentStrain.value.fullScientificName],
  ['DSM number', currentStrain.value.dsmNumber],
  ['Other strain number', currentStrain.value.strainNumber],
  ['Domain', currentStrain.value.domain],
  ['Phylum', currentStrain.value.phylum],
  ['Class', currentStrain.value.classField],
  ['Order', currentStrain.value.order],
  ['Family', currentStrain.value.family],
  ['Genus', currentStrain.value.genus],
  ['Species', currentStrain.value.species],
  ['Optimum pH', range(currentStrain.value.phOptimumMin, currentStrain.value.phOptimumMax)],
  ['Growth pH', range(currentStrain.value.phGrowthMin, currentStrain.value.phGrowthMax)],
  ['Optimum salinity (%)', range(currentStrain.value.saltOptimumMin, currentStrain.value.saltOptimumMax)],
  ['Growth salinity (%)', range(currentStrain.value.saltGrowthMin, currentStrain.value.saltGrowthMax)],
  ['IAA production (μg/mL)', currentStrain.value.iaaProduction],
  ['Phosphate solubilization (μg/mL)', currentStrain.value.phosphateSolubilization],
  ['Nitrogen fixation (μmol C₂H₄/h/mg protein)', currentStrain.value.nitrogenFixation],
  ['EPS production (mg/L)', currentStrain.value.epsProduction],
  ['ACC deaminase (μmol α-KB/h/mg protein)', currentStrain.value.accDeaminase],
  ['Isolation source level 1', currentStrain.value.isolationSourceLevel1],
  ['Isolation source level 2', currentStrain.value.isolationSourceLevel2],
  ['Isolation source level 3', currentStrain.value.isolationSourceLevel3],
  ['INSDC accession', currentStrain.value.genomeSequencesInsdcAccession],
  ['Assembly level', currentStrain.value.genomeSequencesAssemblyLevel]
].filter(([, value]) => hasDetailValue(value)))

const range = (min, max) => {
  if (!hasDetailValue(min) && !hasDetailValue(max)) return null
  if (!hasDetailValue(min)) return `≤ ${max}`
  if (!hasDetailValue(max)) return `≥ ${min}`
  return `${min} – ${max}`
}

let pageRequest = 0
const queryPage = async () => {
  const requestId = ++pageRequest
  loading.value = true
  try {
    const params = { ...getFilterParams(), page: pagination.page, pageSize: pagination.pageSize }
    const result = await queryPageApi(params)
    if (requestId !== pageRequest) return
    if (result.code) {
      rows.value = result.data.rows
      pagination.total = result.data.total
    } else {
      ElMessage.error(result.msg || 'Failed to load this page. Please retry.')
    }
  } catch (error) {
    if (requestId === pageRequest) console.error('[strains] page request failed', error)
  } finally {
    if (requestId === pageRequest) loading.value = false
  }
}

// Apply the emitted value explicitly before requesting data; all pager controls
// use the same path, including direct page entry and page-size changes.
const onPageChange = page => {
  pagination.page = page
  queryPage()
}
const onPageSizeChange = size => {
  pagination.pageSize = size
  pagination.page = 1
  queryPage()
}

const reset = () => {
  Object.keys(filters).forEach(key => { filters[key] = '' })
  pagination.page = 1
  refreshIsolationOptions(false)
  queryPage()
}

const openDetails = (row) => {
  currentStrain.value = row
  dialogVisible.value = true
}

onMounted(() => {
  refreshIsolationOptions(false)
  filters.scientificName = String(route.query.scientificName || '')
  showAdvanced.value = route.path !== '/strains'
  queryPage()
})

watch(() => route.path, path => {
  showAdvanced.value = path !== '/strains'
})
</script>

<template>
  <div class="strain-page">
    <div class="page-title">
      <div>
        <h1>Strain Search</h1>
        <p>Explore strains by name, taxonomy and isolation source.</p>
      </div>
      <div class="actions">
        <el-button type="primary" @click="$router.push('/strains/advanced-search')">Advanced search</el-button>
        <el-button :class="{ 'filter-toggle-active': showAdvanced }" :icon="showAdvanced ? ArrowUp : ArrowDown" :aria-expanded="showAdvanced" aria-controls="advanced-filters" @click="showAdvanced = !showAdvanced">
          {{ showAdvanced ? 'Hide advanced filters' : 'Advanced filters' }}
        </el-button>
        <el-button type="success" :loading="exporting" @click="exportExcel">Export Excel</el-button>
      </div>
    </div>

    <el-card shadow="never" class="search-card">
      <el-form label-position="top" @submit.prevent="pagination.page = 1; queryPage()">
        <div class="filter-section-heading"><div class="section-icon"><el-icon><Search /></el-icon></div><div><h2>Find a strain</h2><p>Start with a name or identifier.</p></div></div>
        <div class="filter-grid basic-grid">
        <el-form-item label="Scientific name">
          <el-input v-model="filters.scientificName" placeholder="e.g. Bacillus subtilis" clearable />
        </el-form-item>
        <el-form-item label="Strain number">
          <el-input v-model="filters.strainNumber" placeholder="Enter a strain number" clearable />
        </el-form-item>
        <el-form-item label="Strain ID">
          <el-input v-model="filters.strainId" placeholder="Enter an exact strain ID" clearable />
        </el-form-item>
        </div>
        <el-collapse-transition>
        <div v-show="showAdvanced" id="advanced-filters" class="advanced-filters">
          <section class="filter-section" aria-label="Taxonomy filters">
          <div class="filter-section-heading"><div class="section-icon"><el-icon><Filter /></el-icon></div><div><h2>Taxonomy</h2><p>Narrow your search from domain to species.</p></div><span class="section-badge">7 fields</span></div>
          <div class="filter-grid taxonomy-grid">
          <el-form-item v-for="[key, label] in advancedFields" :key="key" :label="label">
            <el-input v-model="filters[key]" :placeholder="`Enter ${label.toLowerCase()}`" clearable />
          </el-form-item>
          </div>
          </section>
          <section class="filter-section isolation-section" aria-label="Isolation source filters">
          <div class="filter-section-heading"><div class="section-icon"><el-icon><Filter /></el-icon></div><div><h2>Isolation source</h2><p>Select any level; related choices update automatically.</p></div><span class="section-badge">3 levels</span></div>
          <div class="filter-grid basic-grid">
          <el-form-item v-for="level in [1, 2, 3]" :key="level" :label="`Isolation source level ${level}`">
            <el-select
              v-model="filters[`isolationSourceLevel${level}`]"
              filterable
              clearable
              :loading="isolationLoading"
              placeholder="Select any level"
              class="iso-input"
              @change="onIsolationChange"
              @visible-change="onIsolationVisibleChange"
            >
              <el-option
                v-for="value in isolationOptions[`level${level}`]"
                :key="value"
                :label="value"
                :value="value"
              />
            </el-select>
          </el-form-item>
          </div>
          </section>
        </div>
        </el-collapse-transition>
        <div class="filter-footer">
          <span class="filter-hint">{{ showAdvanced ? 'Filled fields are combined with AND.' : 'Use advanced filters to refine your results.' }}</span>
          <div class="filter-buttons"><el-button :icon="RefreshRight" @click="reset">Reset</el-button><el-button type="primary" :icon="Search" :loading="loading" native-type="submit">Search strains</el-button></div>
        </div>
      </el-form>
    </el-card>

    <el-table v-loading="loading" :data="rows" border stripe>
      <el-table-column prop="number" label="Strain ID" min-width="120" />
      <el-table-column prop="scientificName" label="Scientific name" min-width="190" />
      <el-table-column prop="strainNumber" label="Strain number" min-width="150" />
      <el-table-column prop="domain" label="Domain" min-width="110" />
      <el-table-column prop="phylum" label="Phylum" min-width="130" />
      <el-table-column prop="classField" label="Class" min-width="130" />
      <el-table-column prop="genus" label="Genus" min-width="130" />
      <el-table-column prop="species" label="Species" min-width="130" />
      <el-table-column fixed="right" label="Action" width="110">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetails(row)">Details</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="pagination.page"
      v-model:page-size="pagination.pageSize"
      :page-sizes="[10, 20, 50, 100]"
      :total="pagination.total"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="onPageSizeChange"
      @current-change="onPageChange"
    />

    <el-dialog v-model="dialogVisible" title="Strain details" width="760px">
      <el-descriptions :column="2" border>
        <el-descriptions-item
          v-for="[label, value] in detailItems"
          :key="label"
          :label="label"
        >
          <a
            v-if="label === 'INSDC accession' && currentStrain.insdcAccessionLink && value"
            :href="currentStrain.insdcAccessionLink"
            target="_blank"
            rel="noopener noreferrer"
          >{{ value }}</a>
          <span v-else>{{ value ?? '-' }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<style scoped>
.strain-page {
  --el-color-primary: #246857;
  --el-color-primary-light-3: #598f81;
  --el-color-primary-light-9: #edf5f1;
  max-width: 1600px;
  margin: 0 auto;
  padding: 32px;
}

.page-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
}

h1 {
  margin: 0 0 6px;
}

.page-title p {
  margin: 0;
  color: #909399;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.actions .el-button + .el-button { margin-left: 0; }
.filter-toggle-active { color: #246857; border-color: #9bbcaf; background: #edf5f1; }

.search-card {
  margin-bottom: 24px;
  border: 1px solid #e0e8e3;
  border-radius: 16px;
  box-shadow: 0 6px 24px rgba(33, 63, 48, .04);
}

.search-card :deep(.el-card__body) { padding: 28px 28px 0; }
.filter-section-heading { display: flex; align-items: center; gap: 12px; margin-bottom: 22px; }
.section-icon { display: flex; align-items: center; justify-content: center; width: 38px; height: 38px; flex-shrink: 0; background: #eaf2ed; color: #37745c; border-radius: 10px; font-size: 18px; }
.filter-section-heading h2 { font-size: 15px; font-weight: 600; line-height: 1.4; margin: 0 0 4px; color: #2d463a; }
.filter-section-heading p { margin: 0; color: #8b978f; font-size: 12px; line-height: 1.5; }
.section-badge { margin-left: auto; flex-shrink: 0; padding: 4px 9px; border: 1px solid #dce7df; border-radius: 20px; font-size: 10px; color: #799282; background: white; }
.filter-grid { display: grid; gap: 18px 24px; }
.basic-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
.taxonomy-grid { grid-template-columns: repeat(4, minmax(0, 1fr)); }
.filter-grid .el-form-item { margin: 0; min-width: 0; }
.filter-grid :deep(.el-form-item__label) { margin-bottom: 8px; padding: 0; line-height: 1.4; font-size: 12px; font-weight: 500; color: #52645a; }
.filter-grid :deep(.el-input__wrapper) { min-height: 40px; box-sizing: border-box; border-radius: 8px; box-shadow: 0 0 0 1px #dce5df inset; padding: 0 13px; }
.filter-grid :deep(.el-input__wrapper:hover) { box-shadow: 0 0 0 1px #a9c0b2 inset; }
.filter-grid :deep(.el-input__wrapper.is-focus) { box-shadow: 0 0 0 1px #37745c inset; }
.filter-grid :deep(.el-select) { width: 100%; }
.filter-grid :deep(.el-select__wrapper) { min-height: 40px; border-radius: 8px; }
.advanced-filters { padding-top: 24px; }
.filter-section { padding: 22px; border: 1px solid #e5ece7; border-radius: 12px; background: #f8faf8; }
.filter-section + .filter-section { margin-top: 18px; }
.filter-footer { display: flex; justify-content: space-between; align-items: center; gap: 20px; margin-top: 26px; padding: 20px 0; border-top: 1px solid #edf1ee; }
.filter-hint { color: #8b978f; font-size: 12px; }
.filter-buttons { display: flex; flex-shrink: 0; gap: 10px; }
.filter-buttons .el-button { min-height: 38px; padding: 0 20px; border-radius: 8px; margin: 0; }

.iso-input {
  width: 100%;
}

.el-pagination {
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 1100px) {
  .taxonomy-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
  .page-title { align-items: flex-start; flex-direction: column; }
}

@media (max-width: 720px) {
  .strain-page { padding: 18px 12px; }
  .search-card :deep(.el-card__body) { padding: 20px 16px 0; }
  .basic-grid, .taxonomy-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .filter-grid { gap: 16px; }
  .filter-section { padding: 16px; }
  .filter-footer { align-items: flex-start; flex-direction: column; gap: 12px; }
  .page-title {
    align-items: flex-start;
    flex-direction: column;
  }
}

@media (max-width: 480px) {
  .basic-grid, .taxonomy-grid { grid-template-columns: 1fr; }
  .section-badge { display: none; }
  .filter-buttons { width: 100%; }
  .filter-buttons .el-button { flex: 1; }
}
</style>

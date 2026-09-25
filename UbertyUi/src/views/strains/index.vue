<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { isolationSourceOptionsApi, queryPageApi } from '@/api/strain'

const route = useRoute()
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
])

const range = (min, max) => {
  if (min == null && max == null) return null
  if (min == null) return `≤ ${max}`
  if (max == null) return `≥ ${min}`
  return `${min} – ${max}`
}

const queryPage = async () => {
  loading.value = true
  try {
    const params = { page: pagination.page, pageSize: pagination.pageSize }
    Object.entries(filters).forEach(([key, value]) => {
      const normalized = value.trim()
      if (normalized) params[key] = normalized
    })
    const result = await queryPageApi(params)
    if (result.code) {
      rows.value = result.data.rows
      pagination.total = result.data.total
    }
  } finally {
    loading.value = false
  }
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
        <p>Data source: microbial_strains_pro</p>
      </div>
      <div class="actions">
        <el-button @click="showAdvanced = !showAdvanced">
          {{ showAdvanced ? 'Hide advanced filters' : 'Advanced filters' }}
        </el-button>
        <el-button tag="a" type="success" href="/api/strain/export">Export Excel</el-button>
      </div>
    </div>

    <el-card shadow="never" class="search-card">
      <el-form :inline="true">
        <el-form-item label="Scientific name">
          <el-input v-model="filters.scientificName" clearable @keyup.enter="queryPage" />
        </el-form-item>
        <el-form-item label="Strain number">
          <el-input v-model="filters.strainNumber" clearable @keyup.enter="queryPage" />
        </el-form-item>
        <el-form-item label="Strain ID">
          <el-input v-model="filters.strainId" clearable @keyup.enter="queryPage" />
        </el-form-item>
        <template v-if="showAdvanced">
          <el-form-item v-for="[key, label] in advancedFields" :key="key" :label="label">
            <el-input v-model="filters[key]" clearable @keyup.enter="queryPage" />
          </el-form-item>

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
        </template>
        <el-form-item>
          <el-button type="primary" @click="pagination.page = 1; queryPage()">Search</el-button>
          <el-button @click="reset">Reset</el-button>
        </el-form-item>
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
      @size-change="pagination.page = 1; queryPage()"
      @current-change="queryPage"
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
  padding: 24px;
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
  gap: 8px;
}

.search-card {
  margin-bottom: 18px;
}

.iso-input {
  width: 200px;
}

.el-pagination {
  justify-content: flex-end;
  margin-top: 18px;
}

@media (max-width: 720px) {
  .page-title {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>

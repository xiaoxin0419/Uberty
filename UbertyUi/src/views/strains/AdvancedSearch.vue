<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Delete, Link, Plus, Download, Search, ArrowLeft } from '@element-plus/icons-vue'
import { advancedSearchApi } from '@/api/strain'
import { fieldGroups, searchFields, operators, needsValue, validateGroups } from './searchFields'
import { hasDetailValue } from './detailValue'

const route = useRoute()
const router = useRouter()
let nextId = 0
const makeCondition = (data = {}) => ({ id: ++nextId, field: '', operator: 'contains', value: '', ...data })
const groups = ref([[makeCondition()]])
const appliedGroups = ref([])
const rows = ref([])
const loading = ref(false)
const error = ref('')
const page = ref(1)
const pageSize = ref(10)
const total = ref(0)
const selected = ref([])
const currentStrain = ref(null)
const detailsVisible = ref(false)
let requestId = 0
const allSelected = computed(() => rows.value.length > 0 && selected.value.length === rows.value.length)
const conditionCount = computed(() => groups.value.reduce((sum, group) => sum + group.length, 0))
const getValue = (row, field) => row[field === 'strainId' ? 'number' : field]
const detailItems = computed(() => {
  if (!currentStrain.value) return []
  const numericFields = ['phOptimumMin', 'phOptimumMax', 'phGrowthMin', 'phGrowthMax', 'saltOptimumMin', 'saltOptimumMax', 'saltGrowthMin', 'saltGrowthMax', 'iaaProduction', 'phosphateSolubilization', 'nitrogenFixation', 'epsProduction', 'accDeaminase']
  return [
    ...searchFields.map(([key, label]) => [key, label, getValue(currentStrain.value, key)]),
    ...numericFields.map(key => [key, key.replace(/([A-Z])/g, ' $1'), currentStrain.value[key]])
  ].filter(([, , value]) => hasDetailValue(value))
})
const examples = [
  { title: 'Bacillus isolated from soil', groups: [[
    { field: 'genus', operator: 'equals', value: 'Bacillus' },
    { field: 'isolationSourceLevel2', operator: 'contains', value: 'soil' }
  ]] },
  { title: 'Bacillus or Pseudomonas', groups: [
    [{ field: 'genus', operator: 'equals', value: 'Bacillus' }],
    [{ field: 'genus', operator: 'equals', value: 'Pseudomonas' }]
  ] },
  { title: 'Strains with a genome accession', groups: [[
    { field: 'genomeSequencesInsdcAccession', operator: 'notEmpty', value: '' }
  ]] }
]

const readQuery = () => {
  const onlyBlank = groups.value.length === 1 && groups.value[0].length === 1 &&
    !groups.value[0][0].field && !groups.value[0][0].value.trim()
  return onlyBlank ? [] : validateGroups(groups.value)
}

async function fetchResults() {
  const id = ++requestId
  loading.value = true
  error.value = ''
  selected.value = []
  rows.value = []
  total.value = 0
  try {
    const result = await advancedSearchApi({ page: page.value, pageSize: pageSize.value, queryGroups: appliedGroups.value })
    if (id !== requestId) return
    if (!result?.code || !Array.isArray(result.data?.rows)) throw new Error(result?.msg || 'Invalid search response.')
    rows.value = result.data.rows
    total.value = Number(result.data.total)
  } catch (err) {
    if (id === requestId) error.value = err.response?.data?.message || err.message || 'Search failed. Please try again.'
  } finally {
    if (id === requestId) loading.value = false
  }
}

async function submit() {
  try {
    const query = readQuery()
    const q = query.length ? JSON.stringify(query) : undefined
    if (route.query.q === q) {
      appliedGroups.value = query
      page.value = 1
      await fetchResults()
    } else {
      await router.replace({ path: route.path, query: q ? { q } : {} })
    }
  } catch (err) { ElMessage.warning(err.message) }
}

function removeCondition(groupIndex, conditionIndex) {
  groups.value[groupIndex].splice(conditionIndex, 1)
  if (!groups.value[groupIndex].length) groups.value.splice(groupIndex, 1)
  if (!groups.value.length) groups.value = [[makeCondition()]]
}

function reset() {
  groups.value = [[makeCondition()]]
  submit()
}

async function copyQuery() {
  try {
    const query = readQuery()
    const resolved = router.resolve({ path: route.path, query: query.length ? { q: JSON.stringify(query) } : {} })
    await navigator.clipboard.writeText(new URL(resolved.href, window.location.origin).href)
    ElMessage.success('Query link copied')
  } catch (err) { ElMessage.warning(err.message || 'Unable to copy the query link.') }
}

function useExample(example) {
  groups.value = example.groups.map(group => group.map(condition => makeCondition(condition)))
}

function selectPage(checked) {
  selected.value = checked ? rows.value.map(row => row.id) : []
}

function downloadCsv() {
  const chosen = rows.value.filter(row => selected.value.includes(row.id))
  if (!chosen.length) return
  const escape = value => {
    let text = String(value ?? '')
    if (/^[\s]*[=+@-]/.test(text)) text = `'${text}`
    return `"${text.replace(/"/g, '""')}"`
  }
  const lines = [searchFields.map(([, label]) => label), ...chosen.map(row => searchFields.map(([key]) => getValue(row, key)))]
  const blob = new Blob(['\uFEFF' + lines.map(line => line.map(escape).join(',')).join('\r\n')], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = 'uberty-selected-strains.csv'
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

function openDetails(row) {
  currentStrain.value = row
  detailsVisible.value = true
}

watch(() => route.query.q, async q => {
  ++requestId
  try {
    const query = q ? validateGroups(JSON.parse(String(q))) : []
    appliedGroups.value = query
    groups.value = query.length ? query.map(group => group.map(condition => makeCondition(condition))) : [[makeCondition()]]
    page.value = 1
    await fetchResults()
  } catch {
    loading.value = false
    rows.value = []
    selected.value = []
    total.value = 0
    error.value = 'This query link is invalid. Reset the query to start again.'
  }
}, { immediate: true })
</script>

<template>
  <main class="advanced-page">
    <header class="search-header">
      <router-link to="/index" class="brand"><img src="/favicon.png" alt="" />Uberty</router-link>
      <el-button :icon="ArrowLeft" @click="router.push('/strains')">Basic search</el-button>
    </header>
    <nav class="breadcrumb" aria-label="Breadcrumb">
      <router-link to="/index">Home</router-link><span>/</span><router-link to="/strains">Strain Data Center</router-link><span>/</span><span>Advanced search</span>
    </nav>
    <div class="page-heading"><div><h1>Advanced search</h1><p>Build a query. Discover the strains that match.</p></div><span class="data-label">UBERTY · STRAIN DATA CENTER</span></div>

    <div class="search-workspace">
      <aside class="query-panel">
        <div class="panel-heading"><h2>Query</h2><el-button link :icon="Link" @click="copyQuery">Copy query link</el-button></div>
        <p class="query-help">Match all conditions within a group (AND), or any group (OR).</p>
        <form @submit.prevent="submit">
          <template v-for="(group, groupIndex) in groups" :key="group[0].id">
            <div v-if="groupIndex" class="or-divider"><span>OR</span></div>
            <div class="condition-group">
              <div class="group-heading">GROUP {{ String(groupIndex + 1).padStart(2, '0') }}<span>Match all</span></div>
              <div v-for="(condition, conditionIndex) in group" :key="condition.id" class="condition-row">
                <span v-if="conditionIndex" class="and-label">AND</span>
                <div class="condition-field">
                  <el-select v-model="condition.field" filterable placeholder="Choose field" :aria-label="`Field for condition ${conditionIndex + 1} in group ${groupIndex + 1}`">
                    <el-option-group v-for="category in fieldGroups" :key="category.label" :label="category.label">
                      <el-option v-for="[key, label] in category.fields" :key="key" :label="label" :value="key" />
                    </el-option-group>
                  </el-select>
                  <el-button :icon="Delete" text aria-label="Remove condition" title="Remove condition" @click="removeCondition(groupIndex, conditionIndex)" />
                </div>
                <div class="condition-value">
                  <el-select v-model="condition.operator" aria-label="Comparison operator">
                    <el-option v-for="[key, label] in operators" :key="key" :label="label" :value="key" />
                  </el-select>
                  <el-input v-if="needsValue(condition.operator)" v-model="condition.value" maxlength="500" placeholder="Value, or * for any entry" aria-label="Search value" clearable />
                  <span v-else class="no-value">No value needed</span>
                </div>
              </div>
              <el-button class="add-and" link :icon="Plus" :disabled="conditionCount >= 50" @click="group.push(makeCondition())">Add AND</el-button>
            </div>
          </template>
          <el-button class="add-or" :icon="Plus" :disabled="groups.length >= 10 || conditionCount >= 50" @click="groups.push([makeCondition()])">Add OR group</el-button>
          <div class="query-actions"><el-button type="primary" native-type="submit" :icon="Search" :loading="loading">Submit query</el-button><el-button @click="reset">Reset</el-button></div>
        </form>

        <el-collapse class="query-guides">
          <el-collapse-item title="SEARCH FIELDS OVERVIEW" name="fields">
            <div v-for="category in fieldGroups" :key="category.label" class="field-overview"><h4>{{ category.label }}</h4><p>{{ category.fields.map(([, label]) => label).join(' · ') }}</p></div>
            <p>Contains matches part of a value; equals matches the full value. Use * with contains for any non-empty entry. Negative comparisons exclude missing values; add an OR group with “is empty” to include them.</p>
          </el-collapse-item>
          <el-collapse-item title="SEE EXAMPLES" name="examples">
            <button v-for="example in examples" :key="example.title" type="button" class="example-button" @click="useExample(example)">{{ example.title }} <span>↗</span></button>
            <p>Choose an example, adjust the values, then submit.</p>
          </el-collapse-item>
        </el-collapse>
      </aside>

      <section v-loading="loading" class="results-panel" aria-label="Search results" :aria-busy="loading">
        <div class="results-heading"><h2>Results <span aria-live="polite">{{ total.toLocaleString() }} hits</span></h2><el-pagination v-model:current-page="page" :page-size="pageSize" :total="total" :pager-count="5" layout="prev, pager, next" :disabled="loading" @current-change="fetchResults" /></div>
        <div class="result-toolbar">
          <el-checkbox :model-value="allSelected" :indeterminate="selected.length > 0 && !allSelected" :disabled="!rows.length" @change="selectPage">Select this page</el-checkbox>
          <el-button :icon="Download" :disabled="!selected.length" @click="downloadCsv">Download CSV ({{ selected.length }})</el-button>
        </div>
        <p class="selection-note">Selections apply to the current page. Submit to apply changes to your query.</p>
        <div v-if="error" class="error-state" role="alert"><p>{{ error }}</p><el-button @click="fetchResults">Retry</el-button></div>
        <el-empty v-else-if="!loading && !rows.length" description="No strains match this query. Try fewer conditions or add an OR group." />
        <el-checkbox-group v-else v-model="selected" class="result-list">
          <article v-for="row in rows" :key="row.id" class="strain-result">
            <el-checkbox :label="row.id" :aria-label="`Select ${row.scientificName || row.number}`"><span class="sr-only">Select {{ row.scientificName || row.number }}</span></el-checkbox>
            <div class="strain-summary"><button type="button" class="strain-name" @click="openDetails(row)">{{ row.scientificName || 'Unnamed strain' }}</button>
              <p><span>Strain ID:</span> {{ row.number || '—' }}<template v-if="row.dsmNumber"><span class="metadata-separator">·</span><span>DSM:</span> {{ row.dsmNumber }}</template></p>
              <p v-if="row.strainNumber"><span>Strain number:</span> {{ row.strainNumber }}</p>
              <p v-if="row.genus || row.phylum"><span>Taxonomy:</span> {{ [row.phylum, row.genus, row.species].filter(Boolean).join(' › ') }}</p>
              <p v-if="row.isolationSourceLevel1 || row.isolationSourceLevel2 || row.isolationSourceLevel3"><span>Isolation source:</span> {{ [row.isolationSourceLevel1, row.isolationSourceLevel2, row.isolationSourceLevel3].filter(Boolean).join(' › ') }}</p>
            </div>
            <el-button link type="primary" class="details-button" @click="openDetails(row)">Details →</el-button>
          </article>
        </el-checkbox-group>
        <div class="results-footer"><span>{{ rows.length }} shown · {{ total.toLocaleString() }} total</span><el-pagination v-model:current-page="page" v-model:page-size="pageSize" :page-sizes="[10, 20, 50, 100]" :total="total" :pager-count="5" layout="sizes, prev, next" :disabled="loading" @size-change="page = 1; fetchResults()" @current-change="fetchResults" /></div>
      </section>
    </div>

    <el-dialog v-model="detailsVisible" title="Strain details" width="min(760px, 94vw)">
      <el-descriptions v-if="currentStrain" :column="1" border>
        <el-descriptions-item v-for="[key, label, value] in detailItems" :key="key" :label="label">{{ value }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </main>
</template>

<style scoped>
.advanced-page { --accent: #246857; --el-color-primary: #246857; --el-color-primary-light-3: #598f81; --el-color-primary-light-9: #edf5f1; min-height: 100vh; color: #293c38; background: #f5f7f6; padding: 0 40px 40px; }
.search-header { display: flex; align-items: center; justify-content: space-between; padding: 22px 0; border-bottom: 1px solid #dce4e0; }
.brand { display: flex; align-items: center; gap: 10px; font: 32px Georgia, serif; text-decoration: none; color: #234d40; }
.brand img { width: 46px; height: 46px; object-fit: contain; }
.breadcrumb { display: flex; flex-wrap: wrap; gap: 12px; padding: 22px 0; font-size: 12px; color: #77857f; }
.breadcrumb a { color: var(--accent); text-decoration: none; }
.page-heading { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin: 10px 0 28px; }
h1 { font: 36px Georgia, serif; margin: 0 0 10px; }
.page-heading p { margin: 0; color: #77857f; font-size: 14px; }
.data-label { font-size: 10px; letter-spacing: 1.6px; color: #77857f; }
.search-workspace { display: grid; grid-template-columns: minmax(360px, 420px) minmax(0, 1fr); border: 1px solid #dce4e0; border-radius: 12px; overflow: hidden; background: white; }
.query-panel { padding: 24px; border-right: 1px solid #dce4e0; background: #fbfcfb; }
.panel-heading, .results-heading, .result-toolbar, .results-footer { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
h2 { margin: 0; font-size: 20px; font-weight: 600; }
.query-help, .query-guides p { font-size: 12px; line-height: 1.7; color: #75817b; }
.query-help { margin: 12px 0 24px; }
.condition-group { border: 1px solid #dce6df; border-left: 3px solid #8faf9f; border-radius: 6px; background: white; padding: 14px; }
.group-heading { display: flex; justify-content: space-between; font-size: 10px; letter-spacing: 1px; color: #647e70; margin-bottom: 14px; }
.group-heading span { letter-spacing: 0; color: #89948e; }
.condition-field { display: flex; align-items: center; gap: 4px; }
.condition-field .el-select { flex: 1; min-width: 0; }
.condition-field .el-button { padding: 8px; }
.condition-value { display: grid; grid-template-columns: 135px minmax(0, 1fr); gap: 6px; margin-top: 8px; }
.condition-value .el-select { width: 100%; }
.and-label { display: block; font-size: 10px; letter-spacing: 1px; color: #779282; margin: 12px 0; }
.no-value { align-self: center; font-size: 12px; color: #89948e; }
.add-and { margin-top: 14px; color: var(--accent); }
.or-divider { display: flex; align-items: center; gap: 12px; margin: 14px 0; font-size: 11px; font-weight: 600; color: #7f8b84; }
.or-divider::before, .or-divider::after { content: ''; flex: 1; height: 1px; background: #dce4e0; }
.add-or { margin-top: 16px; }
.query-actions { display: flex; margin: 24px 0; padding-bottom: 24px; border-bottom: 1px solid #e3e9e5; }
.query-guides { border: 0; }
.query-guides :deep(.el-collapse-item__header), .query-guides :deep(.el-collapse-item__wrap) { background: transparent; }
.query-guides :deep(.el-collapse-item__header) { font-size: 11px; letter-spacing: .5px; }
.field-overview h4 { margin: 14px 0 4px; color: #456754; }
.field-overview p { margin: 0; }
.example-button { display: flex; width: 100%; justify-content: space-between; gap: 8px; padding: 12px 0; background: none; border: 0; border-bottom: 1px solid #e3e9e5; color: var(--accent); cursor: pointer; text-align: left; }
.results-panel { min-width: 0; padding: 24px 28px; min-height: 560px; }
.results-heading { flex-wrap: wrap; border-bottom: 1px solid #e3e9e5; padding-bottom: 20px; }
.results-heading h2 span { font: 12px Arial, sans-serif; background: #edf4ef; padding: 5px 10px; border-radius: 20px; margin-left: 10px; color: #597566; }
.result-toolbar { margin: 18px 0 4px; flex-wrap: wrap; }
.selection-note { font-size: 11px; color: #829087; margin: 0 0 18px; }
.strain-result { display: flex; align-items: flex-start; gap: 16px; padding: 20px 16px; border-top: 1px solid #eef1ef; }
.strain-result:nth-child(odd) { background: #f6f8f6; }
.strain-summary { flex: 1; min-width: 0; overflow-wrap: anywhere; }
.strain-name { border: 0; padding: 0; background: none; color: var(--accent); font: italic 19px Georgia, serif; text-align: left; cursor: pointer; text-decoration: underline; text-underline-offset: 4px; margin: 3px 0 8px; }
.strain-summary p { margin: 4px 0; font-size: 12px; line-height: 1.5; color: #465c50; }
.strain-summary p span { color: #859087; }
.metadata-separator { margin: 0 8px; }
.details-button { margin-top: 4px; font-size: 12px; }
.results-footer { flex-wrap: wrap; padding-top: 20px; font-size: 12px; color: #829087; }
.error-state { padding: 30px 15px; color: #b64e42; }
.sr-only { position: absolute; width: 1px; height: 1px; padding: 0; margin: -1px; overflow: hidden; clip: rect(0, 0, 0, 0); white-space: nowrap; border: 0; }
@media (max-width: 1050px) { .advanced-page { padding: 0 20px 24px; } .search-workspace { grid-template-columns: minmax(320px, 370px) minmax(0, 1fr); } .query-panel, .results-panel { padding: 18px; } .data-label, .details-button { display: none; } }
@media (max-width: 760px) { .advanced-page { padding: 0 12px 24px; } .search-workspace { grid-template-columns: 1fr; } .query-panel { border-right: 0; border-bottom: 1px solid #dce4e0; } h1 { font-size: 30px; } .strain-result { padding: 16px 10px; gap: 10px; } .results-panel { padding: 18px 12px; } }
</style>

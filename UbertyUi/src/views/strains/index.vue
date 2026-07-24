<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
// Keep only the page query API
import { queryPageApi } from '@/api/strain'

const route = useRoute()

// 1. Search form object - mapping to API parameter names
const searchForm = ref({
  scientificName: '',
  strainNumber: '',
  strainId: ''
})

// 2. Table display data
const tableData = ref([])

// 3. Pagination state
const pagination = ref({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 4. Dialog state
const dialogVisible = ref(false)
const currentStrain = ref({})
const activeTab = ref('basic')

// Lifecycle hook - trigger query on page load
onMounted(() => {
  // 检查 URL 查询参数，如果有则填充搜索表单
  if (route.query.scientificName) {
    searchForm.value.scientificName = route.query.scientificName
  }
  queryPage()
})

// --- Logic Functions ---

// Execute paginated conditional query
const queryPage = async () => {
  const result = await queryPageApi(
    searchForm.value.scientificName,
    searchForm.value.strainNumber,
    searchForm.value.strainId,
    pagination.value.currentPage,
    pagination.value.pageSize
  );

  if (result.code) {
    tableData.value = result.data.rows
    pagination.value.total = result.data.total
  }
}

// Handle change in records per page
const handleSizeChange = (pageSize) => {
  pagination.value.pageSize = pageSize
  queryPage()
}

// Handle change in current page number
const handleCurrentChange = (page) => {
  pagination.value.currentPage = page
  queryPage()
}

// Clear search bar and re-query
const clear = () => {
  searchForm.value = { scientificName: '', strainNumber: '', strainId: '' }
  queryPage()
}

// Open detail dialog
const openDetailDialog = (row) => {
  currentStrain.value = { ...row }
  activeTab.value = 'basic'
  dialogVisible.value = true
}
</script>

<template>
  <div class="container">
    <!-- Top Title -->
    <div id="title">Strain Information Query</div>
    <br>

    <!-- Conditional Search Form -->
    <el-form :inline="true" :model="searchForm" class="search-form">
      <el-form-item label="Scientific Name">
        <el-input 
          v-model="searchForm.scientificName" 
          placeholder="Enter scientific name" 
          clearable 
          @keyup.enter="queryPage" 
        />
      </el-form-item>
      
      <el-form-item label="Strain Number">
        <el-input 
          v-model="searchForm.strainNumber" 
          placeholder="Enter strain number" 
          clearable 
          @keyup.enter="queryPage" 
        />
      </el-form-item>
      
      <el-form-item label="Strain ID">
        <el-input 
          v-model="searchForm.strainId" 
          placeholder="Enter Strain ID" 
          clearable 
          @keyup.enter="queryPage" 
        />
      </el-form-item>

      <el-form-item>
        <el-button type="primary" @click="queryPage">Search</el-button>
        <el-button type="info" @click="clear">Reset</el-button>
      </el-form-item>
    </el-form>
    
    <!-- Data List Table -->
    <el-table :data="tableData" border style="width: 100%" stripe>
      <el-table-column type="index" label="No." width="70" align="center"/>
      
      <!-- Strain ID (Own strain number) -->
      <el-table-column prop="number" label="Strain ID" align="center" width="120" />
      
      <!-- Strain Number (Other database strain number) -->
      <el-table-column prop="strainNumber" label="Strain Number" align="center" width="160" />
      
      <!-- Scientific Name -->
      <el-table-column prop="scientificName" label="Scientific Name" align="center" min-width="180" />
      
      <!-- Domain -->
      <el-table-column prop="domain" label="Domain" align="center" width="120" />
      
      <!-- Phylum -->
      <el-table-column prop="phylum" label="Phylum" align="center" width="120" />
      
      <!-- Class -->
      <el-table-column prop="classField" label="Class" align="center" width="120" />
      
      <!-- Order -->
      <el-table-column prop="order" label="Order" align="center" width="120" />
      
      <!-- Family -->
      <el-table-column prop="family" label="Family" align="center" width="120" />
      
      <!-- Genus -->
      <el-table-column prop="genus" label="Genus" align="center" width="120" />
      
      <!-- Species -->
      <el-table-column prop="species" label="Species" align="center" width="120" />

      <!-- Action -->
      <el-table-column label="Action" align="center" width="120">
        <template #default="scope">
          <el-button 
            type="primary" 
            size="small" 
            @click="openDetailDialog(scope.row)"
          >
            View Details
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <br>

    <!-- Pagination -->
    <el-pagination
      v-model:current-page="pagination.currentPage"
      v-model:page-size="pagination.pageSize"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      :total="pagination.total"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />

    <!-- Detail Dialog -->
    <el-dialog
      v-model="dialogVisible"
      title="Strain Details"
      width="90%"
      :close-on-click-modal="false"
    >
      <el-scrollbar height="700px">
        <!-- Basic Info Card -->
        <el-card class="mb-4" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>Basic Information</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-descriptions :column="1" border>
                <el-descriptions-item label="Strain ID">
                  {{ currentStrain.strainNumber || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Strain Name">
                  {{ currentStrain.scientificName || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Full Scientific Name">
                  {{ currentStrain.fullScientificName || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Type Strain">
                  {{ currentStrain.typeStrain === 1 ? 'Yes' : (currentStrain.typeStrain === 0 ? 'No' : '-') }}
                </el-descriptions-item>
              </el-descriptions>
            </el-col>
            <el-col :span="8">
              <el-descriptions :column="1" border>
                <el-descriptions-item label="Domain">
                  {{ currentStrain.domain || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Phylum">
                  {{ currentStrain.phylum || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Class">
                  {{ currentStrain.classField || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Order">
                  {{ currentStrain.order || '-' }}
                </el-descriptions-item>
              </el-descriptions>
            </el-col>
            <el-col :span="8">
              <el-descriptions :column="1" border>
                <el-descriptions-item label="Family">
                  {{ currentStrain.family || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Genus">
                  {{ currentStrain.genus || '-' }}
                </el-descriptions-item>
                <el-descriptions-item label="Species">
                  {{ currentStrain.species || '-' }}
                </el-descriptions-item>
              </el-descriptions>
            </el-col>
          </el-row>
        </el-card>

        <!-- Tabs for Detailed Information -->
        <el-tabs v-model="activeTab" class="strain-tabs">
          <!-- Morphology Tab -->
          <el-tab-pane label="Morphology" name="morphology">
            <el-card shadow="hover">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="Gram Stain">
                      {{ currentStrain.gramStain || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Cell Length">
                      {{ currentStrain.cellLengthMin !== undefined && currentStrain.cellLengthMax !== undefined ? currentStrain.cellLengthMin + '-' + currentStrain.cellLengthMax + ' μm' : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Cell Width">
                      {{ currentStrain.cellWidthMin !== undefined && currentStrain.cellWidthMax !== undefined ? currentStrain.cellWidthMin + '-' + currentStrain.cellWidthMax + ' μm' : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Cell Shape">
                      {{ currentStrain.cellShape || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Motility">
                      <span v-if="currentStrain.motility === 1 || currentStrain.motility === 0">
                        {{ currentStrain.motility === 1 ? 'Yes' : 'No' }}
                        <span v-if="currentStrain.motilityConfidence" style="color: #909399; font-size: 12px; margin-left: 8px;">
                          (Confidence: {{ currentStrain.motilityConfidence.toFixed(1) }}%)
                          <el-tag size="small" type="info" style="margin-left: 4px;">AI</el-tag>
                        </span>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                    <el-descriptions-item label="Flagellum Arrangement">
                      {{ currentStrain.flagellumArrangement || '-' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="Colony Size">
                      {{ currentStrain.colonySizeMin !== undefined && currentStrain.colonySizeMax !== undefined ? currentStrain.colonySizeMin + '-' + currentStrain.colonySizeMax + ' mm' : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Colony Color">
                      {{ currentStrain.colonyColor || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Colony Shape">
                      {{ currentStrain.colonyShape || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Incubation Period">
                      {{ currentStrain.incubationPeriod || '-' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
              </el-row>
            </el-card>
          </el-tab-pane>

          <!-- Growth Conditions Tab -->
          <el-tab-pane label="Growth Conditions" name="growth">
            <el-card shadow="hover">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="Medium Name">
                      {{ currentStrain.mediumName || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Medium Growth">
                      {{ currentStrain.mediumGrowth === 1 || currentStrain.mediumGrowth === 'yes' ? 'Yes' : (currentStrain.mediumGrowth === 0 || currentStrain.mediumGrowth === 'no' ? 'No' : '-') }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Temperature Growth">
                      {{ currentStrain.tempGrowth === 1 || currentStrain.tempGrowth === 'positive' ? 'Positive' : (currentStrain.tempGrowth === 0 || currentStrain.tempGrowth === 'negative' ? 'Negative' : '-') }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Optimum Temperature">
                      {{ currentStrain.tempOptimumMin ? currentStrain.tempOptimumMin + ' °C' : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Growth Temperature Range">
                      {{ currentStrain.tempGrowthMin !== undefined && currentStrain.tempGrowthMax !== undefined ? currentStrain.tempGrowthMin + '-' + currentStrain.tempGrowthMax + ' °C' : '-' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="pH Ability">
                      {{ currentStrain.phAbility === 1 || currentStrain.phAbility === 'positive' ? 'Positive' : (currentStrain.phAbility === 0 || currentStrain.phAbility === 'negative' ? 'Negative' : '-') }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Optimum pH">
                      {{ currentStrain.phOptimumMin !== undefined && currentStrain.phOptimumMax !== undefined ? parseFloat(currentStrain.phOptimumMin).toFixed(1) + '-' + parseFloat(currentStrain.phOptimumMax).toFixed(1) : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Growth pH Range">
                      {{ currentStrain.phGrowthMin !== undefined && currentStrain.phGrowthMax !== undefined ? parseFloat(currentStrain.phGrowthMin).toFixed(1) + '-' + parseFloat(currentStrain.phGrowthMax).toFixed(1) : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="pH Range Type">
                      {{ currentStrain.phRangeType || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Oxygen Tolerance">
                      <span v-if="currentStrain.oxygenTolerance">
                        {{ currentStrain.oxygenTolerance }}
                        <span v-if="currentStrain.oxygenToleranceConfidence" style="color: #909399; font-size: 12px; margin-left: 8px;">
                          (Confidence: {{ currentStrain.oxygenToleranceConfidence.toFixed(1) }}%)
                          <el-tag size="small" type="info" style="margin-left: 4px;">AI</el-tag>
                        </span>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                    <el-descriptions-item label="Spore Formation">
                      <span v-if="currentStrain.sporeFormation === 1 || currentStrain.sporeFormation === 0">
                        {{ currentStrain.sporeFormation === 1 ? 'Yes' : 'No' }}
                        <span v-if="currentStrain.sporeFormationConfidence" style="color: #909399; font-size: 12px; margin-left: 8px;">
                          (Confidence: {{ currentStrain.sporeFormationConfidence.toFixed(1) }}%)
                          <el-tag size="small" type="info" style="margin-left: 4px;">AI</el-tag>
                        </span>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
              </el-row>
              <el-row :gutter="20" class="mt-4">
                <el-col :span="24">
                  <el-descriptions :column="3" border>
                    <el-descriptions-item label="Salt Type">
                      {{ currentStrain.saltType || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Salt Growth">
                      {{ currentStrain.saltGrowth === 1 || currentStrain.saltGrowth === 'positive' ? 'Positive' : (currentStrain.saltGrowth === 0 || currentStrain.saltGrowth === 'negative' ? 'Negative' : '-') }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Optimum Salt">
                      {{ currentStrain.saltOptimumMin !== undefined && currentStrain.saltOptimumMax !== undefined ? currentStrain.saltOptimumMin + '-' + currentStrain.saltOptimumMax + ' % (w/v)' : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Growth Salt">
                      {{ currentStrain.saltGrowthMin !== undefined && currentStrain.saltGrowthMax !== undefined ? currentStrain.saltGrowthMin + '-' + currentStrain.saltGrowthMax + ' % (w/v)' : '-' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
              </el-row>
            </el-card>
          </el-tab-pane>

          <!-- Isolation & Location Tab -->
          <el-tab-pane label="Isolation & Location" name="isolation">
            <el-card shadow="hover">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="Isolation Source Level 1">
                      {{ currentStrain.isolationSourceLevel1 || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Isolation Source Level 2">
                      {{ currentStrain.isolationSourceLevel2 || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Isolation Source Level 3">
                      {{ currentStrain.isolationSourceLevel3 || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Sample Type">
                      {{ currentStrain.sampleType || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Sampling Date">
                      {{ currentStrain.samplingDate || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Isolation Procedure">
                      {{ currentStrain.isolationProcedure || '-' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="Geographic Location">
                      {{ currentStrain.geographicLocation || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Country">
                      {{ currentStrain.country || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Country ISO 3 Code">
                      {{ currentStrain.countryIso3Code || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Continent">
                      {{ currentStrain.continent || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Latitude">
                      {{ currentStrain.latitude || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Longitude">
                      {{ currentStrain.longitude || '-' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
              </el-row>
            </el-card>
          </el-tab-pane>

          <!-- Genomic Information Tab -->
          <el-tab-pane label="Genomic Information" name="genomic">
            <el-card shadow="hover">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="Genome Sequences Description">
                      {{ currentStrain.genomeSequencesDescription || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="Genome Sequences Assembly Level">
                      {{ currentStrain.genomeSequencesAssemblyLevel || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="INSDC Accession">
                      <span v-if="currentStrain.genomeSequencesInsdcAccession">
                        {{ currentStrain.genomeSequencesInsdcAccession.trim().replace(/\s+/g, ' ') }}
                        <a v-if="currentStrain.insdcAccessionLink" :href="currentStrain.insdcAccessionLink" target="_blank" style="color: #409eff; margin-left: 8px;">
                          <el-icon><Link /></el-icon> Link
                        </a>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                    <el-descriptions-item label="BV-BRC Accession">
                      <span v-if="currentStrain.genomeSequencesBvBrcAccession">
                        {{ currentStrain.genomeSequencesBvBrcAccession }}
                        <a v-if="currentStrain.bvBrcAccessionLink" :href="currentStrain.bvBrcAccessionLink" target="_blank" style="color: #409eff; margin-left: 8px;">
                          <el-icon><Link /></el-icon> Link
                        </a>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                    <el-descriptions-item label="IMG Accession">
                      <span v-if="currentStrain.genomeSequencesImgAccession">
                        {{ currentStrain.genomeSequencesImgAccession }}
                        <a v-if="currentStrain.imgAccessionLink" :href="currentStrain.imgAccessionLink" target="_blank" style="color: #409eff; margin-left: 8px;">
                          <el-icon><Link /></el-icon> Link
                        </a>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                    <el-descriptions-item label="NCBI Tax ID (Genome)">
                      <span v-if="currentStrain.genomeSequencesNcbiTaxId">
                        {{ currentStrain.genomeSequencesNcbiTaxId }}
                        <a v-if="currentStrain.ncbiTaxLinkGenome" :href="currentStrain.ncbiTaxLinkGenome" target="_blank" style="color: #409eff; margin-left: 8px;">
                          <el-icon><Link /></el-icon> Link
                        </a>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="GC Content">
                      {{ currentStrain.gcContent || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="GC Content Method">
                      {{ currentStrain.gcContentMethod ? currentStrain.gcContentMethod.trim() : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="16S Sequences Description">
                      {{ currentStrain.sequencesDescription16s || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="16S Sequences Accession">
                      {{ currentStrain.sequencesAccession16s ? currentStrain.sequencesAccession16s.trim() : '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="16S Sequences Length">
                      {{ currentStrain.sequencesLength16s || '-' }}
                    </el-descriptions-item>
                    <el-descriptions-item label="16S Sequences Database">
                      <span v-if="currentStrain.sequencesDatabase16s">
                        <a :href="currentStrain.sequencesDatabase16s" target="_blank" style="color: #409eff;">
                          <el-icon><Link /></el-icon> Link
                        </a>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                    <el-descriptions-item label="NCBI Tax ID (16S)">
                      <span v-if="currentStrain.sequencesNcbiTaxId16s">
                        {{ currentStrain.sequencesNcbiTaxId16s }}
                        <a v-if="currentStrain.ncbiTaxLink16s" :href="currentStrain.ncbiTaxLink16s" target="_blank" style="color: #409eff; margin-left: 8px;">
                          <el-icon><Link /></el-icon> Link
                        </a>
                      </span>
                      <span v-else>-</span>
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
              </el-row>
            </el-card>
          </el-tab-pane>
        </el-tabs>
      </el-scrollbar>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">Close</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>


<style scoped>
.container {
  padding: 20px;
}

#title {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  border-left: 4px solid #409eff; /* Left blue decorative bar */
  padding-left: 15px;
  margin-bottom: 20px;
}

.search-form {
  background-color: #f9f9f9;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 24px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.05);
}

/* Header styling */
:deep(.el-table__header) {
  background-color: #f5f7fa;
}

/* Dialog styling */
:deep(.el-dialog__body) {
  padding: 24px;
}

:deep(.el-dialog__header) {
  border-bottom: 1px solid #e4e7ed;
  margin-bottom: 20px;
}

:deep(.el-dialog__title) {
  font-size: 18px;
  font-weight: bold;
  color: #333;
}

.dialog-footer {
  text-align: right;
}

/* Card styling */
.card-header {
  display: flex;
  align-items: center;
  font-size: 16px;
  font-weight: bold;
  color: #333;
}

.mb-4 {
  margin-bottom: 20px;
}

.mt-4 {
  margin-top: 20px;
}

/* Tabs styling */
.strain-tabs {
  margin-top: 20px;
}

:deep(.el-tabs__header) {
  margin-bottom: 20px;
}

:deep(.el-tabs__item) {
  font-size: 14px;
  font-weight: 500;
}

:deep(.el-tabs__active-bar) {
  background-color: #409eff;
}

/* Descriptions styling */
:deep(.el-descriptions__label) {
  font-weight: 500;
  color: #606266;
}

:deep(.el-descriptions__content) {
  color: #303133;
}

/* Scrollbar styling */
:deep(.el-scrollbar__wrap) {
  scrollbar-width: thin;
}

:deep(.el-scrollbar__wrap::-webkit-scrollbar) {
  width: 6px;
}

:deep(.el-scrollbar__wrap::-webkit-scrollbar-track) {
  background: #f1f1f1;
  border-radius: 3px;
}

:deep(.el-scrollbar__wrap::-webkit-scrollbar-thumb) {
  background: #c1c1c1;
  border-radius: 3px;
}

:deep(.el-scrollbar__wrap::-webkit-scrollbar-thumb:hover) {
  background: #a8a8a8;
}
</style>
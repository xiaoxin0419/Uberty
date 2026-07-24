<script setup>
import { onMounted, ref } from 'vue'
import { queryPageApi } from '@/api/strain'

// 搜索选项
const searchOptions = ref([
  { 
    label: 'Isolation Source', 
    value: 'isolationSource', 
    checked: false,
    children: [
      { label: 'Level 1', value: 'isolationSourceLevel1', checked: false },
      { label: 'Level 2', value: 'isolationSourceLevel2', checked: false },
      { label: 'Level 3', value: 'isolationSourceLevel3', checked: false }
    ]
  },
  { label: 'Sample Type', value: 'sampleType', checked: false },
  { label: 'Sampling Date', value: 'samplingDate', checked: false },
  { label: 'Geographic Location', value: 'geographicLocation', checked: false },
  { label: 'Country', value: 'country', checked: false },
  { label: 'Country ISO 3 Code', value: 'countryIso3Code', checked: false },
  { label: 'Continent', value: 'continent', checked: false },
  { label: 'Latitude', value: 'latitude', checked: false },
  { label: 'Longitude', value: 'longitude', checked: false }
])

// 选中的选项
const selectedOptions = ref([])

// 搜索表单对象
const searchForm = ref({
  isolationSourceLevel1: '',
  isolationSourceLevel2: '',
  isolationSourceLevel3: '',
  sampleType: '',
  samplingDate: '',
  geographicLocation: '',
  country: '',
  countryIso3Code: '',
  continent: '',
  latitude: '',
  longitude: ''
})

// 表格显示数据
const tableData = ref([])

// 分页状态
const pagination = ref({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

// 对话框状态
const dialogVisible = ref(false)
const currentStrain = ref({})
const activeTab = ref('basic')

// 生命周期钩子 - 页面加载时触发查询
onMounted(() => {
  queryPage()
})

// 执行分页条件查询
const queryPage = async () => {
  // 去除所有输入字段的前后空格
  const trimmedForm = {}
  for (const key in searchForm.value) {
    if (typeof searchForm.value[key] === 'string') {
      trimmedForm[key] = searchForm.value[key].trim()
    } else {
      trimmedForm[key] = searchForm.value[key]
    }
  }

  const result = await queryPageApi(
    '', // scientificName
    '', // strainNumber
    '', // number
    pagination.value.currentPage,
    pagination.value.pageSize,
    '', // domain
    '', // phylum
    '', // classField
    '', // order
    '', // family
    '', // genus
    '', // species
    '', // gramStain
    '', // cellShape
    '', // motility
    '', // oxygenTolerance
    trimmedForm.country,
    trimmedForm.continent,
    trimmedForm.isolationSourceLevel1,
    trimmedForm.isolationSourceLevel2,
    trimmedForm.isolationSourceLevel3,
    trimmedForm.sampleType,
    trimmedForm.samplingDate,
    trimmedForm.geographicLocation,
    trimmedForm.countryIso3Code,
    trimmedForm.latitude,
    trimmedForm.longitude
  );

  if (result.code) {
    tableData.value = result.data.rows
    pagination.value.total = result.data.total
  }
}

// 处理每页记录数变化
const handleSizeChange = (pageSize) => {
  pagination.value.pageSize = pageSize
  queryPage()
}

// 处理当前页码变化
const handleCurrentChange = (page) => {
  pagination.value.currentPage = page
  queryPage()
}

// 清空搜索栏并重新查询
const clear = () => {
  // 清空表单
  searchForm.value = {
    isolationSourceLevel1: '',
    isolationSourceLevel2: '',
    isolationSourceLevel3: '',
    sampleType: '',
    samplingDate: '',
    geographicLocation: '',
    country: '',
    countryIso3Code: '',
    continent: '',
    latitude: '',
    longitude: ''
  }
  // 取消所有选项
  searchOptions.value.forEach(option => {
    option.checked = false
    if (option.children) {
      option.children.forEach(child => {
        child.checked = false
      })
    }
  })
  // 清空选中的选项
  selectedOptions.value = []
  queryPage()
}

// 打开详情对话框
const openDetailDialog = (row) => {
  currentStrain.value = { ...row }
  activeTab.value = 'basic'
  dialogVisible.value = true
}

// 检查选项是否被选中
const isOptionChecked = (value) => {
  // 首先检查直接选项
  let option = searchOptions.value.find(opt => opt.value === value)
  if (option) {
    return option.checked
  }
  
  // 然后检查子选项
  for (const opt of searchOptions.value) {
    if (opt.children) {
      const childOption = opt.children.find(child => child.value === value)
      if (childOption) {
        return childOption.checked
      }
    }
  }
  
  return false
}
</script>

<template>
  <div class="container">
    <!-- 顶部标题 -->
    <div id="title">Isolation Source Search</div>
    <br>

    <!-- 搜索区域 -->
    <div class="search-container">
      <!-- 左侧搜索内容 -->
      <div class="search-content">
        <!-- 表单滚动容器 -->
        <div class="form-scroll-container">
          <el-form :model="searchForm" class="search-form">
            <!-- 动态生成搜索框 -->
            <div v-if="isOptionChecked('isolationSourceLevel1')" class="search-item">
              <el-form-item label="Isolation Source Level 1">
                <el-input 
                  v-model="searchForm.isolationSourceLevel1" 
                  placeholder="Enter isolation source level 1" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('isolationSourceLevel2')" class="search-item">
              <el-form-item label="Isolation Source Level 2">
                <el-input 
                  v-model="searchForm.isolationSourceLevel2" 
                  placeholder="Enter isolation source level 2" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('isolationSourceLevel3')" class="search-item">
              <el-form-item label="Isolation Source Level 3">
                <el-input 
                  v-model="searchForm.isolationSourceLevel3" 
                  placeholder="Enter isolation source level 3" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('sampleType')" class="search-item">
              <el-form-item label="Sample Type">
                <el-input 
                  v-model="searchForm.sampleType" 
                  placeholder="Enter sample type" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('samplingDate')" class="search-item">
              <el-form-item label="Sampling Date">
                <el-input 
                  v-model="searchForm.samplingDate" 
                  placeholder="Enter sampling date" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('geographicLocation')" class="search-item">
              <el-form-item label="Geographic Location">
                <el-input 
                  v-model="searchForm.geographicLocation" 
                  placeholder="Enter geographic location" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('country')" class="search-item">
              <el-form-item label="Country">
                <el-input 
                  v-model="searchForm.country" 
                  placeholder="Enter country" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('countryIso3Code')" class="search-item">
              <el-form-item label="Country ISO 3 Code">
                <el-input 
                  v-model="searchForm.countryIso3Code" 
                  placeholder="Enter country ISO 3 code" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('continent')" class="search-item">
              <el-form-item label="Continent">
                <el-input 
                  v-model="searchForm.continent" 
                  placeholder="Enter continent" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('latitude')" class="search-item">
              <el-form-item label="Latitude">
                <el-input 
                  v-model="searchForm.latitude" 
                  placeholder="Enter latitude" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
            <div v-if="isOptionChecked('longitude')" class="search-item">
              <el-form-item label="Longitude">
                <el-input 
                  v-model="searchForm.longitude" 
                  placeholder="Enter longitude" 
                  clearable 
                  @keyup.enter="queryPage" 
                />
              </el-form-item>
            </div>
          </el-form>
        </div>
        
        <!-- 搜索按钮 -->
        <div class="search-buttons">
          <el-button type="primary" @click="queryPage" size="large">Search</el-button>
          <el-button type="info" @click="clear" size="large" style="margin-left: 20px;">Reset</el-button>
        </div>
      </div>
      
      <!-- 右侧选项 -->
      <div class="search-options">
        <h3>Search Options</h3>
        <div class="options-scroll">
          <div v-for="option in searchOptions" :key="option.value" class="option-item">
            <div v-if="option.children" class="parent-option">
              <el-checkbox 
                :label="option.value"
                :checked="option.checked"
                @change="(val) => {
                  option.checked = val
                  // 当父选项被勾选时，自动勾选所有子选项
                  if (val) {
                    option.children.forEach(child => {
                      child.checked = true
                      if (!selectedOptions.value.includes(child.value)) {
                        selectedOptions.value.push(child.value)
                      }
                    })
                  } else {
                    // 当父选项被取消勾选时，自动取消勾选所有子选项
                    option.children.forEach(child => {
                      child.checked = false
                      const index = selectedOptions.value.indexOf(child.value)
                      if (index > -1) {
                        selectedOptions.value.splice(index, 1)
                      }
                    })
                  }
                }"
              >
                {{ option.label }}
              </el-checkbox>
              <div class="child-options">
                <el-checkbox 
                  v-for="child in option.children" 
                  :key="child.value" 
                  :label="child.value"
                  :checked="child.checked"
                  @change="(val) => {
                    child.checked = val
                    // 检查是否所有子选项都被勾选
                    const allChecked = option.children.every(c => c.checked)
                    option.checked = allChecked
                    if (allChecked && !selectedOptions.value.includes(option.value)) {
                      selectedOptions.value.push(option.value)
                    } else if (!allChecked) {
                      const index = selectedOptions.value.indexOf(option.value)
                      if (index > -1) {
                        selectedOptions.value.splice(index, 1)
                      }
                    }
                  }"
                >
                  {{ child.label }}
                </el-checkbox>
              </div>
            </div>
            <el-checkbox 
              v-else 
              :label="option.value"
              :checked="option.checked"
              @change="(val) => {
                option.checked = val
              }"
            >
              {{ option.label }}
            </el-checkbox>
          </div>
        </div>
      </div>
    </div>
    
    <!-- 表格容器 -->
    <div class="table-container">
    <!-- 数据列表表格 -->
    <el-table :data="tableData" border style="width: 100%" stripe>
      <el-table-column type="index" label="No." width="70" align="center"/>
      
      <!-- Strain ID -->
      <el-table-column prop="number" label="Strain ID" align="center" width="120" />
      
      <!-- Strain Number -->
      <el-table-column prop="strainNumber" label="Strain Number" align="center" width="160" />
      
      <!-- Scientific Name -->
      <el-table-column prop="scientificName" label="Scientific Name" align="center" min-width="180" />
      
      <!-- Isolation Source Hierarchy -->
      <el-table-column label="Isolation Source" align="center" min-width="200">
        <template #default="scope">
          <div class="isolation-source-hierarchy">
            <div class="level-item level-1">{{ scope.row.isolationSourceLevel1 || '-' }}</div>
            <div v-if="scope.row.isolationSourceLevel2" class="level-item level-2">{{ scope.row.isolationSourceLevel2 }}</div>
            <div v-if="scope.row.isolationSourceLevel3" class="level-item level-3">{{ scope.row.isolationSourceLevel3 }}</div>
          </div>
        </template>
      </el-table-column>
      
      <!-- Sample Type -->
      <el-table-column prop="sampleType" label="Sample Type" align="center" width="150" />
      
      <!-- Sampling Date -->
      <el-table-column prop="samplingDate" label="Sampling Date" align="center" width="150" />
      
      <!-- Geographic Location -->
      <el-table-column prop="geographicLocation" label="Geographic Location" align="center" min-width="180" />
      
      <!-- Country -->
      <el-table-column prop="country" label="Country" align="center" width="120" />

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

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="pagination.currentPage"
      v-model:page-size="pagination.pageSize"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      :total="pagination.total"
      @size-change="handleSizeChange"
      @current-change="handleCurrentChange"
    />
    </div>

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
                    <el-descriptions-item label="Growth Temperature">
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
                    <el-descriptions-item label="Growth pH">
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

/* 搜索容器布局 */
.search-container {
  display: flex;
  gap: 24px;
  margin-bottom: 24px;
  height: 450px;
  transition: all 0.3s ease;
}

/* 左侧搜索内容 */
.search-content {
  flex: 1;
  background-color: #ffffff;
  padding: 24px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  transition: all 0.3s ease;
}

/* 表单滚动容器 */
.form-scroll-container {
  flex: 1;
  overflow-y: auto;
  margin-bottom: 20px;
  padding-right: 8px;
}

/* 滚动条样式 */
.form-scroll-container::-webkit-scrollbar {
  width: 8px;
}

.form-scroll-container::-webkit-scrollbar-track {
  background: #f5f7fa;
  border-radius: 4px;
}

.form-scroll-container::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.form-scroll-container::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

.search-content:hover {
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);
}

/* 右侧搜索选项 */
.search-options {
  width: 320px;
  background-color: #ffffff;
  padding: 24px;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  transition: all 0.3s ease;
}

.search-options:hover {
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.1);
}

.search-options h3 {
  margin-top: 0;
  margin-bottom: 20px;
  font-size: 18px;
  font-weight: 600;
  color: #333;
  display: flex;
  align-items: center;
  gap: 8px;
}

.search-options h3::before {
  content: '⚙️';
  font-size: 16px;
}

/* 选项滚动区域 */
.options-scroll {
  flex: 1;
  overflow-y: auto;
  margin-bottom: 20px;
  padding-right: 8px;
}

/* 搜索项 */
.search-item {
  margin-bottom: 20px;
  transition: all 0.2s ease;
}

.search-item:hover {
  transform: translateX(4px);
}

/* 搜索按钮 */
.search-buttons {
  margin-top: 24px;
  text-align: center;
  padding-top: 20px;
  border-top: 1px solid #f0f0f0;
  display: flex;
  gap: 16px;
  justify-content: center;
}

/* 复选框布局 */
:deep(.el-checkbox-group) {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

/* 复选框样式 */
:deep(.el-checkbox) {
  padding: 8px 12px;
  border-radius: 6px;
  transition: all 0.2s ease;
  cursor: pointer;
}

:deep(.el-checkbox:hover) {
  background-color: #f5f7fa;
}

:deep(.el-checkbox__input.is-checked .el-checkbox__inner) {
  background-color: #409eff;
  border-color: #409eff;
}

/* 输入框样式 */
:deep(.el-input) {
  width: 100%;
  transition: all 0.3s ease;
}

:deep(.el-input__wrapper) {
  border-radius: 6px;
  transition: all 0.3s ease;
}

:deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.1);
}

:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

/* 按钮样式 */
:deep(.el-button) {
  border-radius: 6px;
  transition: all 0.3s ease;
  padding: 10px 24px;
  font-weight: 500;
}

:deep(.el-button--primary) {
  background-color: #409eff;
  border-color: #409eff;
}

:deep(.el-button--primary:hover) {
  background-color: #66b1ff;
  border-color: #66b1ff;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
}

:deep(.el-button--info) {
  background-color: #f0f2f5;
  border-color: #f0f2f5;
  color: #606266;
}

:deep(.el-button--info:hover) {
  background-color: #e4e7ed;
  border-color: #e4e7ed;
  color: #303133;
}

/* 滚动条样式 */
.search-content::-webkit-scrollbar,
.options-scroll::-webkit-scrollbar {
  width: 8px;
}

.search-content::-webkit-scrollbar-track,
.options-scroll::-webkit-scrollbar-track {
  background: #f5f7fa;
  border-radius: 4px;
}

.search-content::-webkit-scrollbar-thumb,
.options-scroll::-webkit-scrollbar-thumb {
  background: #c1c1c1;
  border-radius: 4px;
  transition: all 0.3s ease;
}

.search-content::-webkit-scrollbar-thumb:hover,
.options-scroll::-webkit-scrollbar-thumb:hover {
  background: #a8a8a8;
}

/* 表格容器 */
.table-container {
  overflow-x: auto;
  margin-bottom: 20px;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

/* 表格样式 */
:deep(.el-table) {
  border-radius: 12px;
  overflow: hidden;
  box-shadow: none;
  transition: all 0.3s ease;
  width: auto;
  min-width: 100%;
}

:deep(.el-table:hover) {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

:deep(.el-table th) {
  background-color: #f5f7fa;
  font-weight: 600;
  color: #333;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

:deep(.el-table tr:hover > td) {
  background-color: #f5f7fa !important;
}

/* 表格单元格样式 */
:deep(.el-table td) {
  line-height: 20px;
  min-height: 32px;
  white-space: normal;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: all 0.3s ease;
  min-width: 100px;
  max-width: 200px;
}

/* 隔离源层级列的单元格样式 */
:deep(.el-table td) .isolation-source-hierarchy {
  white-space: normal;
  overflow: visible;
  text-overflow: clip;
}

/* 表头样式 */
:deep(.el-table th) {
  line-height: 32px;
  height: 32px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 表格样式 */
:deep(.el-table) {
  table-layout: auto;
  width: auto;
  min-width: 100%;
}

/* 隔离源层级样式 */
.isolation-source-hierarchy {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 4px 0;
}

.level-item {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  width: 100%;
  line-height: 20px;
  margin: 2px 0;
}

.level-1 {
  font-weight: 600;
  color: #333;
}

.level-2 {
  padding-left: 16px;
  color: #666;
  font-size: 13px;
}

.level-3 {
  padding-left: 32px;
  color: #999;
  font-size: 12px;
}

/* 搜索选项层级样式 */
.option-item {
  margin-bottom: 8px;
}

.parent-option {
  margin-bottom: 4px;
}

.child-options {
  padding-left: 24px;
  margin-top: 4px;
  margin-bottom: 8px;
}

.child-options .el-checkbox {
  display: block;
  margin-bottom: 4px;
}

/* 响应式布局 */
@media (max-width: 1200px) {
  .search-container {
    flex-direction: column;
    height: auto;
  }
  
  .search-options {
    width: 100%;
    margin-top: 20px;
  }
  
  .options-scroll {
    max-height: 300px;
  }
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

/* 响应式布局 */
@media (max-width: 1200px) {
  .search-container {
    flex-direction: column;
  }
  
  .search-options {
    width: 100%;
  }
}
</style>

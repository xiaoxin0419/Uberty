<script setup>
import { ref, computed, onMounted } from 'vue'
import { getDashboardApi } from '@/api/dashboard'

const dashboard = ref({})
const loading = ref(true)

const loadDashboard = async () => {
  loading.value = true
  try {
    const result = await getDashboardApi()
    if (result.code) {
      dashboard.value = result.data
    }
  } finally {
    loading.value = false
  }
}

const yMax = computed(() => {
  return dashboard.value.strains + 100
})

const getBarHeight = (value) => {
  return Math.round((value / yMax.value) * 100) + '%'
}

// 饼图数据
const typeStrainData = computed(() => ({
  yes: dashboard.value.typeStrainYes || 0,
  no: dashboard.value.typeStrainNo || 0
}))

const motilityData = computed(() => ({
  yes: dashboard.value.motilityYes || 0,
  no: dashboard.value.motilityNo || 0
}))

const mediumGrowthData = computed(() => ({
  yes: dashboard.value.mediumGrowthYes || 0,
  no: dashboard.value.mediumGrowthNo || 0
}))

const sporeFormationData = computed(() => ({
  yes: dashboard.value.sporeFormationYes || 0,
  no: dashboard.value.sporeFormationNo || 0
}))

const gramStainData = computed(() => ({
  positive: dashboard.value.gramPositive || 0,
  negative: dashboard.value.gramNegative || 0
}))

const phTypeData = computed(() => ({
  alkaliphile: dashboard.value.alkaliphile || 0,
  acidophile: dashboard.value.acidophile || 0
}))

const oxygenData = computed(() => ({
  aerobe: dashboard.value.aerobe || 0,
  anaerobe: dashboard.value.anaerobe || 0
}))

const continentData = computed(() => [
  { name: 'Asia', value: dashboard.value.asia || 0 },
  { name: 'Africa', value: dashboard.value.africa || 0 },
  { name: 'Europe', value: dashboard.value.europe || 0 },
  { name: 'N. America', value: dashboard.value.northAmerica || 0 },
  { name: 'S. America', value: dashboard.value.southAmerica || 0 },
  { name: 'Oceania', value: dashboard.value.oceania || 0 },
  { name: 'Antarctica', value: dashboard.value.antarctica || 0 }
])

// 计算饼图扇区角度
const getPieSlices = (data) => {
  const total = Object.values(data).reduce((sum, val) => sum + val, 0)
  if (total === 0) return []
  
  let currentAngle = 0
  return Object.entries(data).map(([key, value]) => {
    const angle = (value / total) * 360
    // 设置颜色：yes/positive/aerobe/alkaliphile用绿色，其他用灰色
    const isPrimary = key === 'yes' || key === 'positive' || key === 'aerobe' || key === 'alkaliphile'
    const slice = {
      key,
      value,
      percentage: ((value / total) * 100).toFixed(1),
      startAngle: currentAngle,
      endAngle: currentAngle + angle,
      color: isPrimary ? '#67c23a' : '#e6a23c'
    }
    currentAngle += angle
    return slice
  })
}

const typeStrainSlices = computed(() => getPieSlices(typeStrainData.value))
const motilitySlices = computed(() => getPieSlices(motilityData.value))
const mediumGrowthSlices = computed(() => getPieSlices(mediumGrowthData.value))
const sporeFormationSlices = computed(() => getPieSlices(sporeFormationData.value))
const gramStainSlices = computed(() => getPieSlices(gramStainData.value))
const phTypeSlices = computed(() => getPieSlices(phTypeData.value))
const oxygenSlices = computed(() => getPieSlices(oxygenData.value))

const continentSlices = computed(() => {
  const total = continentData.value.reduce((sum, item) => sum + item.value, 0)
  if (total === 0) return []
  
  let currentAngle = 0
  const colors = ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399', '#c71585', '#00ced1']
  return continentData.value.map((item, index) => {
    const angle = (item.value / total) * 360
    const slice = {
      ...item,
      percentage: ((item.value / total) * 100).toFixed(1),
      startAngle: currentAngle,
      endAngle: currentAngle + angle,
      color: colors[index % colors.length]
    }
    currentAngle += angle
    return slice
  })
})

const getArcPath = (startAngle, endAngle, radius = 80) => {
  const start = polarToCartesian(0, 0, radius, endAngle)
  const end = polarToCartesian(0, 0, radius, startAngle)
  const largeArcFlag = endAngle - startAngle <= 180 ? 0 : 1
  return `M ${start.x} ${start.y} A ${radius} ${radius} 0 ${largeArcFlag} 0 ${end.x} ${end.y}`
}

const polarToCartesian = (cx, cy, radius, angle) => {
  const rad = (angle - 90) * Math.PI / 180
  return {
    x: cx + radius * Math.cos(rad),
    y: cy + radius * Math.sin(rad)
  }
}

const continentMaxValue = computed(() => {
  return Math.max(...continentData.value.map(item => item.value), 1)
})

onMounted(() => {
  loadDashboard()
})
</script>

<template>
  <div class="dashboard-section" v-if="!loading">
    <!-- Dashboard标题 -->
    <h2 class="section-title">Interactive Dashboard</h2>
    
    <!-- 第一行：革兰氏染色 + pH耐受类型 -->
    <div class="chart-grid">
      <el-card shadow="hover" class="chart-card">
        <template #header>
          <div class="card-header">
            <span>Gram Stain</span>
          </div>
        </template>
        <div class="pie-container">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in gramStainSlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="gramStainSlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ gramStainData.positive + gramStainData.negative }}
            </text>
            <text v-if="gramStainSlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Positive: {{ gramStainData.positive }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #909399"></span>
              <span>Negative: {{ gramStainData.negative }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card shadow="hover" class="chart-card">
        <template #header>
          <div class="card-header">
            <span>pH Range Type</span>
          </div>
        </template>
        <div class="pie-container">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in phTypeSlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="phTypeSlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ phTypeData.alkaliphile + phTypeData.acidophile }}
            </text>
            <text v-if="phTypeSlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Alkaliphile: {{ phTypeData.alkaliphile }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #e6a23c"></span>
              <span>Acidophile: {{ phTypeData.acidophile }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 第二行：氧耐受性 + 大陆分布 -->
    <div class="chart-grid">
      <el-card shadow="hover" class="chart-card">
        <template #header>
          <div class="card-header">
            <span>Oxygen Tolerance</span>
          </div>
        </template>
        <div class="pie-container">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in oxygenSlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="oxygenSlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ oxygenData.aerobe + oxygenData.anaerobe }}
            </text>
            <text v-if="oxygenSlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Aerobe: {{ oxygenData.aerobe }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #e6a23c"></span>
              <span>Anaerobe: {{ oxygenData.anaerobe }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card shadow="hover" class="chart-card continent-card">
        <template #header>
          <div class="card-header">
            <span>Geographic Distribution</span>
          </div>
        </template>
        <div class="continent-chart">
          <div class="continent-bars">
            <div v-for="item in continentSlices" :key="item.name" class="continent-bar-item">
              <span class="continent-name">{{ item.name }}</span>
              <div class="continent-bar-wrapper">
                <div class="continent-bar" 
                     :style="{ 
                       width: (item.value / continentMaxValue * 100) + '%',
                       backgroundColor: item.color 
                     }"></div>
              </div>
              <span class="continent-value">{{ item.value }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 第三行：二值字段统计 -->
    <div class="chart-grid binary-charts">
      <el-card shadow="hover" class="chart-card binary-card">
        <template #header>
          <div class="card-header">
            <span>Type Strain</span>
          </div>
        </template>
        <div class="pie-container small-pie">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in typeStrainSlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="typeStrainSlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ typeStrainData.yes + typeStrainData.no }}
            </text>
            <text v-if="typeStrainSlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend small-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Yes: {{ typeStrainData.yes }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #909399"></span>
              <span>No: {{ typeStrainData.no }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card shadow="hover" class="chart-card binary-card">
        <template #header>
          <div class="card-header">
            <span>Motility</span>
          </div>
        </template>
        <div class="pie-container small-pie">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in motilitySlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="motilitySlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ motilityData.yes + motilityData.no }}
            </text>
            <text v-if="motilitySlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend small-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Yes: {{ motilityData.yes }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #909399"></span>
              <span>No: {{ motilityData.no }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card shadow="hover" class="chart-card binary-card">
        <template #header>
          <div class="card-header">
            <span>Medium Growth</span>
          </div>
        </template>
        <div class="pie-container small-pie">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in mediumGrowthSlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="mediumGrowthSlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ mediumGrowthData.yes + mediumGrowthData.no }}
            </text>
            <text v-if="mediumGrowthSlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend small-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Yes: {{ mediumGrowthData.yes }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #909399"></span>
              <span>No: {{ mediumGrowthData.no }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card shadow="hover" class="chart-card binary-card">
        <template #header>
          <div class="card-header">
            <span>Spore Formation</span>
          </div>
        </template>
        <div class="pie-container small-pie">
          <svg viewBox="-100 -100 200 200" class="pie-svg">
            <path v-for="slice in sporeFormationSlices" :key="slice.key" :d="getArcPath(slice.startAngle, slice.endAngle)"
                  :fill="slice.color" class="pie-slice"/>
            <text v-if="sporeFormationSlices.length" x="0" y="-10" text-anchor="middle" class="pie-total">
              {{ sporeFormationData.yes + sporeFormationData.no }}
            </text>
            <text v-if="sporeFormationSlices.length" x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
          </svg>
          <div class="pie-legend small-legend">
            <div class="legend-item">
              <span class="dot" style="background-color: #67c23a"></span>
              <span>Yes: {{ sporeFormationData.yes }}</span>
            </div>
            <div class="legend-item">
              <span class="dot" style="background-color: #909399"></span>
              <span>No: {{ sporeFormationData.no }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
  
  <!-- Loading状态 -->
  <div v-else class="loading-container">
    <el-skeleton animated />
  </div>
</template>

<style scoped>
.dashboard-section {
  padding: 40px 10%;
}

.section-title {
  font-size: 1.5rem;
  border-bottom: 2px solid #eec213;
  display: inline-block;
  margin-bottom: 25px;
}

.chart-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  margin-bottom: 20px;
}

.binary-charts {
  grid-template-columns: repeat(4, 1fr);
}

.chart-card {
  border-radius: 8px;
}

.card-header {
  font-weight: bold;
  color: #333;
}

/* 饼图样式 */
.pie-container {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 10px 0;
}

.small-pie {
  flex-direction: column;
}

.pie-svg {
  width: 160px;
  height: 160px;
  flex-shrink: 0;
}

.small-pie .pie-svg {
  width: 120px;
  height: 120px;
}

.pie-slice {
  stroke: #fff;
  stroke-width: 2;
  transition: opacity 0.3s;
}

.pie-slice:hover {
  opacity: 0.8;
}

.pie-total {
  font-size: 18px;
  font-weight: bold;
  fill: #333;
}

.small-pie .pie-total {
  font-size: 14px;
}

.pie-label {
  font-size: 12px;
  fill: #999;
}

.pie-legend {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.small-legend {
  flex-direction: row;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #666;
}

.small-legend .legend-item {
  font-size: 12px;
}

.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

/* 大陆分布图表 */
.continent-card {
  max-height: 300px;
}

.continent-chart {
  padding: 10px 0;
}

.continent-bars {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.continent-bar-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.continent-name {
  width: 80px;
  font-size: 13px;
  color: #666;
  flex-shrink: 0;
}

.continent-bar-wrapper {
  flex: 1;
  height: 20px;
  background-color: #f5f5f5;
  border-radius: 4px;
  overflow: hidden;
}

.continent-bar {
  height: 100%;
  border-radius: 4px;
  transition: width 0.5s ease;
  min-width: 0;
}

.continent-value {
  width: 50px;
  font-size: 14px;
  font-weight: bold;
  color: #333;
  text-align: right;
  flex-shrink: 0;
}

.loading-container {
  padding: 40px 10%;
}

@media (max-width: 1200px) {
  .binary-charts {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .chart-grid {
    grid-template-columns: 1fr;
  }
  
  .binary-charts {
    grid-template-columns: 1fr;
  }
  
  .dashboard-section {
    padding: 20px 5%;
  }
}
</style>

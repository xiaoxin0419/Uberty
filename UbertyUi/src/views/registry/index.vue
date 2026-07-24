<script setup>
import { ref, onMounted, nextTick, computed, watch } from 'vue'
import { getTaxonomyApi, getCellFeaturesApi, getAdditionalChartsApi } from '@/api/registry'
import * as echarts from 'echarts'

// Loading state
const loading = ref(true)

// Taxonomy section
const activeTaxonomyTab = ref('phylum')
const totalTaxa = ref(0)
const totalStrains = ref(0)
const taxonomyData = ref({
  phylum: [],
  classLevel: [],
  order: [],
  family: [],
  genus: [],
  species: [],
  typeStrains: []
})

const taxonomyTabConfig = ref([
  { key: 'phylum', label: 'Phylum', taxa: 0 },
  { key: 'classLevel', label: 'Class', taxa: 0 },
  { key: 'order', label: 'Order', taxa: 0 },
  { key: 'family', label: 'Family', taxa: 0 },
  { key: 'genus', label: 'Genus', taxa: 0 },
  { key: 'species', label: 'Species', taxa: 0 },
  { key: 'typeStrains', label: 'Type strains', taxa: 0 }
])

// Y轴最大值 = Strains数量 + 100
const yAxisMax = computed(() => {
  return totalStrains.value + 100
})

const getDotPosition = (value) => {
  const currentData = taxonomyData.value[activeTaxonomyTab.value]
  if (!currentData || currentData.length === 0) return 0
  const maxValue = Math.max(...currentData.map(item => item.value), 1)
  return (value / maxValue) * 100
}

// Type Strains 饼图计算
const typeStrainsSlices = computed(() => {
  const data = taxonomyData.value.typeStrains || []
  if (data.length === 0) return []
  
  const total = data.reduce((sum, item) => sum + item.value, 0)
  if (total === 0) return []
  
  const colors = ['#67c23a', '#e6a23c']
  let currentAngle = 0
  
  return data.map((item, index) => {
    const angle = (item.value / total) * 360
    const slice = {
      name: item.name,
      value: item.value,
      percentage: ((item.value / total) * 100).toFixed(1),
      startAngle: currentAngle,
      endAngle: currentAngle + angle,
      color: colors[index % colors.length]
    }
    currentAngle += angle
    return slice
  })
})

const typeStrainsTotal = computed(() => {
  const data = taxonomyData.value.typeStrains || []
  return data.reduce((sum, item) => sum + item.value, 0)
})

// 如果只有一个分类有值（另一个为0），返回其颜色；否则返回null显示饼图
const typeStrainsSingleColor = computed(() => {
  const slices = typeStrainsSlices.value
  // 过滤掉值为0的项
  const nonZeroSlices = slices.filter(s => s.value > 0)
  // 如果只有一个非零项，显示完整圆
  if (nonZeroSlices.length === 1) {
    return nonZeroSlices[0].color
  }
  return null
})

const getArcPath = (startAngle, endAngle, radius = 80) => {
  const center = { x: 0, y: 0 }
  const innerRadius = 0 // 实心饼图从圆心开始
  
  // 计算外弧起点和终点
  const outerStart = polarToCartesian(0, 0, radius, endAngle)
  const outerEnd = polarToCartesian(0, 0, radius, startAngle)
  
  // 计算内弧起点和终点（如果是环形图）
  const innerStart = polarToCartesian(0, 0, innerRadius, endAngle)
  const innerEnd = polarToCartesian(0, 0, innerRadius, startAngle)
  
  const largeArcFlag = endAngle - startAngle <= 180 ? 0 : 1
  
  // 绘制完整扇区：圆心 -> 外弧起点 -> 外弧终点 -> 圆心
  if (innerRadius === 0) {
    return `M ${center.x} ${center.y} L ${outerStart.x} ${outerStart.y} A ${radius} ${radius} 0 ${largeArcFlag} 0 ${outerEnd.x} ${outerEnd.y} Z`
  } else {
    // 环形图
    return `M ${innerStart.x} ${innerStart.y} L ${outerStart.x} ${outerStart.y} A ${radius} ${radius} 0 ${largeArcFlag} 0 ${outerEnd.x} ${outerEnd.y} L ${innerEnd.x} ${innerEnd.y} A ${innerRadius} ${innerRadius} 0 ${largeArcFlag} 1 ${innerStart.x} ${innerStart.y} Z`
  }
}

const polarToCartesian = (cx, cy, radius, angle) => {
  const rad = (angle - 90) * Math.PI / 180
  return {
    x: cx + radius * Math.cos(rad),
    y: cy + radius * Math.sin(rad)
  }
}

const getMaxValue = () => {
  const currentData = taxonomyData.value[activeTaxonomyTab.value]
  if (!currentData || currentData.length === 0) return yAxisMax.value
  const maxValue = Math.max(...currentData.map(item => item.value), 1)
  // 直接使用最大值，不做取整处理
  return maxValue
}

const handleTaxonomyTabClick = (tabKey, taxa) => {
  activeTaxonomyTab.value = tabKey
  totalTaxa.value = taxa
}

// Cell Features section
const activeFeatureTab = ref('cellLength')
const totalFeatures = ref(0)
const cellFeatureData = ref({
  cellLength: [],
  cellWidth: [],
  colonySize: [],
  gramStain: [],
  motility: [],
  sporeFormation: [],
  cellShape: [],
  flagellaArrangement: []
})

const featureTabConfig = ref([
  { key: 'cellLength', label: 'Cell Length' },
  { key: 'cellWidth', label: 'Cell Width' },
  { key: 'colonySize', label: 'Colony Size' },
  { key: 'gramStain', label: 'Gram Stain' },
  { key: 'motility', label: 'Motility' },
  { key: 'sporeFormation', label: 'Spore Formation' },
  { key: 'cellShape', label: 'Cell Shape' },
  { key: 'flagellaArrangement', label: 'Flagella Arrangement' }
])

const handleFeatureTabClick = (tabKey) => {
  activeFeatureTab.value = tabKey
}

// 监听 Tab 切换
watch(activeFeatureTab, () => {
  nextTick(() => {
    initCellFeatureChart()
  })
})

// Additional Charts data
const additionalData = ref({
  isolationSourceData: [],
  countryData: [],
  oxygenTolerance: []
})

// ECharts instances
let isolationChartRef = null
let countryChartRef = null
let oxygenChartRef = null
let cellFeatureChartRef = null

// Load data from API
const loadData = async () => {
  loading.value = true
  try {
    // Load Taxonomy data
    const taxonomyResult = await getTaxonomyApi()
    if (taxonomyResult.code) {
      const data = taxonomyResult.data
      taxonomyData.value = {
        phylum: data.phylum || [],
        classLevel: data.classLevel || [],
        order: data.order || [],
        family: data.family || [],
        genus: data.genus || [],
        species: data.species || [],
        typeStrains: data.typeStrains || []
      }
      
      taxonomyTabConfig.value = [
        { key: 'phylum', label: 'Phylum', taxa: data.phylumCount || 0 },
        { key: 'classLevel', label: 'Class', taxa: data.classCount || 0 },
        { key: 'order', label: 'Order', taxa: data.orderCount || 0 },
        { key: 'family', label: 'Family', taxa: data.familyCount || 0 },
        { key: 'genus', label: 'Genus', taxa: data.genusCount || 0 },
        { key: 'species', label: 'Species', taxa: data.speciesCount || 0 },
        { key: 'typeStrains', label: 'Type strains', taxa: data.totalStrains || 0 }
      ]
      
      totalTaxa.value = data.phylumCount || 0
      totalStrains.value = data.totalStrains || 0
    }
    
    // Load Cell Features data
    const featuresResult = await getCellFeaturesApi()
    if (featuresResult.code) {
      const data = featuresResult.data
      cellFeatureData.value = {
        cellLength: data.cellLength || [],
        cellWidth: data.cellWidth || [],
        colonySize: data.colonySize || [],
        gramStain: data.gramStain || [],
        motility: data.motility || [],
        sporeFormation: data.sporeFormation || [],
        cellShape: data.cellShape || [],
        flagellaArrangement: data.flagellaArrangement || []
      }
      totalFeatures.value = data.totalFeatures || 0
    }
    
    // Load Additional Charts data
    const additionalResult = await getAdditionalChartsApi()
    if (additionalResult.code) {
      additionalData.value = additionalResult.data || {}
    }
  } finally {
    loading.value = false
  }
}

// Watch for loading state change to init charts
watch(loading, async (newValue) => {
  if (!newValue) {
    // Wait for DOM to be fully rendered after loading is false
    await nextTick()
    // Add a small delay to ensure el-card is rendered
    setTimeout(() => {
      initIsolationSourceChart()
      initCountryMapChart()
      initOxygenToleranceChart()
      initCellFeatureChart()
    }, 100)
  }
})

// ========== Isolation Source Sunburst Chart ==========
const initIsolationSourceChart = () => {
  const chartDom = document.getElementById('isolation-source-chart')
  if (!chartDom) {
    console.error('Isolation chart dom not found')
    return
  }
  
  if (isolationChartRef) {
    isolationChartRef.dispose()
  }
  
  isolationChartRef = echarts.init(chartDom)
  const data = additionalData.value.isolationSourceData || []
  
  const option = {
    tooltip: {
      trigger: 'item',
      formatter: (params) => {
        return `${params.name}: ${params.value}`
      }
    },
    series: [{
      type: 'sunburst',
      data: data,
      radius: [0, '90%'],
      label: {
        rotate: 'radial',
        fontSize: 10
      }
    }]
  }
  
  isolationChartRef.setOption(option)
}

// ========== Country Map Chart ==========
const initCountryMapChart = async () => {
  const chartDom = document.getElementById('country-map-chart')
  if (!chartDom) {
    console.error('Country map dom not found')
    return
  }
  
  if (countryChartRef) {
    countryChartRef.dispose()
  }
  
  countryChartRef = echarts.init(chartDom)
  const data = additionalData.value.countryData || []
  
  try {
    // 尝试从CDN加载简化版世界地图
    const response = await fetch('https://raw.githubusercontent.com/holtzy/D3-graph-gallery/master/DATA/world.geojson')
    const geoJson = await response.json()
    echarts.registerMap('world', geoJson)
    
    const option = {
      backgroundColor: '#a8d5e5', // 海洋背景色（图片中的浅蓝色）
      tooltip: {
        trigger: 'item',
        formatter: (params) => {
          if (params.value) {
            return `${params.name}: ${params.value}`
          }
          return `${params.name}: 0`
        }
      },
      visualMap: {
        min: 0,
        max: Math.max(...data.map(item => item.value), 1),
        left: 'left',
        top: 'bottom',
        text: ['High', 'Low'],
        calculable: true,
        inRange: {
          color: ['#50a3ba', '#eac736', '#d94e5d']
        }
      },
      series: [{
        name: 'Country Distribution',
        type: 'map',
        map: 'world',
        roam: true,
        scaleLimit: {
          min: 1,
          max: 5
        },
        emphasis: {
          label: {
            show: true
          },
          itemStyle: {
            areaColor: '#409eff'
          }
        },
        itemStyle: {
          areaColor: '#f5f5f5', // 陆地为浅灰色
          borderColor: '#8ecae6'  // 国界线为浅蓝色
        },
        data: data.map(item => ({
          name: item.name,
          value: item.value
        }))
      }]
    }
    
    countryChartRef.setOption(option)
  } catch (error) {
    console.error('Failed to load world map, using pie chart:', error)
    // Fallback to pie chart
    const option = {
      backgroundColor: '#f5f5f5',
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      series: [{
        type: 'pie',
        radius: '60%',
        data: data.map((item, index) => ({
          name: item.name,
          value: item.value,
          itemStyle: {
            color: ['#409eff', '#67c23a', '#e6a23c', '#f56c6c', '#909399'][index % 5]
          }
        }))
      }]
    }
    countryChartRef.setOption(option)
  }
}

// ========== Oxygen Tolerance Chart ==========
const initOxygenToleranceChart = () => {
  const chartDom = document.getElementById('oxygen-tolerance-chart')
  if (!chartDom) {
    console.error('Oxygen tolerance chart dom not found')
    return
  }
  
  if (oxygenChartRef) {
    oxygenChartRef.dispose()
  }
  
  oxygenChartRef = echarts.init(chartDom)
  const data = additionalData.value.oxygenTolerance || []
  
  // 过滤掉空标签的数据，确保显示为 Unknown
  const filteredData = data.map(item => ({
    ...item,
    type: item.type || 'Unknown'
  }))
  
  // If data has <= 2 items, use pie chart
  if (filteredData.length <= 2) {
    const option = {
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      series: [{
        type: 'pie',
        radius: '60%',
        data: filteredData.map(item => ({
          name: item.type,
          value: item.count
        })),
        emphasis: {
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: 'rgba(0, 0, 0, 0.5)'
          }
        }
      }]
    }
    oxygenChartRef.setOption(option)
  } else {
    // Bar chart
    const option = {
      tooltip: {
        trigger: 'axis',
        axisPointer: {
          type: 'shadow'
        }
      },
      grid: {
        left: '3%',
        right: '4%',
        bottom: '3%',
        containLabel: true
      },
      xAxis: {
        type: 'category',
        data: filteredData.map(item => item.type),
        axisLabel: {
          interval: 0,
          rotate: 30,
          fontSize: 11,
          width: 100,
          overflow: 'truncate',
          formatter: function(value) {
            return value.length > 15 ? value.substring(0, 12) + '...' : value
          }
        }
      },
      yAxis: {
        type: 'value',
        max: yAxisMax.value
      },
      series: [{
        type: 'bar',
        data: filteredData.map(item => item.count),
        itemStyle: {
          color: '#409eff'
        }
      }]
    }
    oxygenChartRef.setOption(option)
  }
}

// ========== Cell Feature Chart ==========
const initCellFeatureChart = () => {
  const chartDom = document.getElementById('cell-feature-chart')
  if (!chartDom) {
    console.error('Cell feature chart dom not found')
    return
  }
  
  if (cellFeatureChartRef) {
    cellFeatureChartRef.dispose()
  }
  
  cellFeatureChartRef = echarts.init(chartDom)
  
  const currentTab = activeFeatureTab.value
  const data = cellFeatureData.value[currentTab] || []
  
  // 计算总数
  const totalCount = data.reduce((sum, item) => sum + (item.count || item.value || 0), 0)

  // 区分是数值型（长度、宽度）、饼图型（分类统计）还是其他
  const isNumeric = ['cellLength', 'cellWidth', 'colonySize'].includes(currentTab)
  const isPieChart = ['gramStain', 'motility', 'sporeFormation', 'cellShape', 'flagellaArrangement'].includes(currentTab)
  
  // 计算 X 轴最大值
  let xAxisMax = null
  if (isNumeric && data.length > 0) {
    const maxValue = Math.max(...data.map(item => item.value || 0))
    xAxisMax = Math.ceil(maxValue) + 1 // 四舍五入后加1
  }

  // 如果是饼图类型，生成饼图配置
  if (isPieChart) {
    const option = {
      backgroundColor: '#fff',
      title: {
        text: `Total: ${totalCount}`,
        right: 20,
        top: 10,
        borderWidth: 1,
        borderColor: '#333',
        padding: [5, 10],
        textStyle: {
          fontSize: 14,
          fontWeight: 'normal'
        }
      },
      tooltip: {
        trigger: 'item',
        formatter: '{b}: {c} ({d}%)'
      },
      legend: {
        orient: 'vertical',
        right: 10,
        top: 'center',
        textStyle: {
          fontSize: 12
        }
      },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        center: ['35%', '50%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 5,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c}',
          fontSize: 11
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 14,
            fontWeight: 'bold'
          }
        },
        data: data.map(item => ({
          name: item.type || item.name || 'Unknown',
          value: item.count || item.value
        }))
      }]
    }
    cellFeatureChartRef.setOption(option)
  } else {
    // 柱状图配置
    const option = {
      backgroundColor: '#fff',
      title: {
        text: `Total: ${totalCount}`,
        right: 20,
        top: 10,
        borderWidth: 1,
        borderColor: '#333',
        padding: [5, 10],
        textStyle: {
          fontSize: 14,
          fontWeight: 'normal'
        }
      },
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' }
      },
      grid: {
        left: '50',
        right: '30',
        bottom: '60',
        top: '60',
        containLabel: true
      },
      xAxis: {
        type: isNumeric ? 'value' : 'category',
        name: isNumeric ? (currentTab === 'cellLength' ? 'Length (μm)' : currentTab === 'cellWidth' ? 'Width (μm)' : 'Size (mm)') : '',
        nameLocation: 'center',
        nameGap: 35,
        data: isNumeric ? undefined : data.map(item => item.name || item.type),
        axisLine: { lineStyle: { color: '#333' } },
        splitLine: { show: false },
        min: isNumeric ? 0 : null,
        max: isNumeric ? xAxisMax : null
      },
      yAxis: {
        type: 'value',
        axisLine: { show: true },
        splitLine: { lineStyle: { type: 'dashed' } }
      },
      series: [
        {
          name: 'Count',
          type: 'bar',
          data: data.map(item => [item.value, item.count || item.value]),
          barWidth: '90%',
          itemStyle: {
            color: '#5b9bd5',
          }
        },
        {
          name: 'Top Dot',
          type: 'scatter',
          symbolSize: 8,
          data: data.map(item => [item.value, item.count || item.value]),
          itemStyle: {
            color: '#ffc000',
            borderColor: '#333',
            borderWidth: 1,
            opacity: 1
          },
          z: 10
        }
      ]
    }
    cellFeatureChartRef.setOption(option)
  }
}

// Handle resize
const handleResize = () => {
  if (isolationChartRef) isolationChartRef.resize()
  if (countryChartRef) countryChartRef.resize()
  if (oxygenChartRef) oxygenChartRef.resize()
  if (cellFeatureChartRef) cellFeatureChartRef.resize()
}

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})
</script>

<template>
  <div class="container">
    <div id="title">Dashboard</div>
    <br>

    <div v-if="loading" class="loading-container">
      <el-skeleton animated />
    </div>

    <div v-else>
      <!-- Country Map - Full Width Row -->
      <div class="dashboard-row-full">
        <el-card shadow="hover" class="dashboard-card-full">
          <template #header>
            <div class="card-header">
              <span class="section-title">Country Map</span>
            </div>
          </template>
          <div id="country-map-chart" class="echarts-container-full"></div>
        </el-card>
      </div>

      <br>

      <!-- Two Charts Per Row -->
      <div class="dashboard-grid">
        <el-card shadow="hover" class="dashboard-card">
          <template #header>
            <div class="card-header">
              <span class="section-title">Isolation Source</span>
            </div>
          </template>
          <div id="isolation-source-chart" class="echarts-container"></div>
        </el-card>

        <el-card shadow="hover" class="dashboard-card">
          <template #header>
            <div class="card-header">
              <span class="section-title">Oxygen Tolerance</span>
            </div>
          </template>
          <div id="oxygen-tolerance-chart" class="echarts-container"></div>
        </el-card>
      </div>

      <br>

      <!-- Original Charts -->
      <div class="dashboard-grid">
        <!-- Taxonomy Section -->
        <el-card shadow="hover" class="dashboard-card">
          <template #header>
            <div class="card-header">
              <span class="section-title">Taxonomy</span>
            </div>
          </template>

          <div class="taxonomy-container">
            <div class="tab-container">
              <div class="taxonomy-tabs">
                <div 
                  v-for="tab in taxonomyTabConfig" 
                  :key="tab.key"
                  class="tab"
                  :class="{ active: activeTaxonomyTab === tab.key }"
                  @click="handleTaxonomyTabClick(tab.key, tab.taxa)"
                >
                  {{ tab.label }}
                </div>
              </div>

              <div class="total-taxa">
                Total: {{ totalTaxa }}
              </div>
            </div>

            <div class="chart-container">
              <!-- Type Strains 饼图 -->
              <div v-if="activeTaxonomyTab === 'typeStrains'" class="type-strains-pie">
                <svg viewBox="-100 -100 200 200" class="pie-svg">
                  <!-- 如果只有一个有值，显示完整圆 -->
                  <template v-if="typeStrainsSingleColor">
                    <circle cx="0" cy="0" r="80" :fill="typeStrainsSingleColor" class="pie-slice"/>
                  </template>
                  <template v-else>
                    <path v-for="(slice, index) in typeStrainsSlices" :key="index" :d="getArcPath(slice.startAngle, slice.endAngle)"
                          :fill="slice.color" class="pie-slice"/>
                  </template>
                  <text x="0" y="-10" text-anchor="middle" class="pie-total">
                    {{ typeStrainsTotal }}
                  </text>
                  <text x="0" y="10" text-anchor="middle" class="pie-label">Total</text>
                </svg>
                <div class="pie-legend">
                  <div class="legend-item" v-for="slice in typeStrainsSlices" :key="slice.name">
                    <span class="dot" :style="{ backgroundColor: slice.color }"></span>
                    <span>{{ slice.name }}: {{ slice.value }}</span>
                  </div>
                </div>
              </div>

              <!-- 其他分类的点图 -->
              <template v-else>
                <div class="x-axis">
                  <div 
                    v-for="i in 10" 
                    :key="i"
                    class="tick"
                  >
                    {{ Math.round((i - 1) * (getMaxValue() / 9)) }}
                  </div>
                </div>

                <div class="data-points">
                  <div 
                    v-for="(item, index) in taxonomyData[activeTaxonomyTab]" 
                    :key="index" 
                    class="data-row"
                  >
                    <div class="taxon-name">{{ item.name }}</div>
                    <div class="line-container">
                      <div class="horizontal-line"></div>
                      <div 
                        class="data-dot" 
                        :style="{ left: getDotPosition(item.value) + '%' }"
                      ></div>
                    </div>
                  </div>
                </div>

                <div class="x-axis-label">
                  Strains
                </div>
              </template>
            </div>
          </div>
        </el-card>

        <!-- Cell Features Section -->
        <el-card shadow="hover" class="dashboard-card">
          <template #header>
            <div class="card-header">
              <span class="section-title">Cell Features</span>
            </div>
          </template>

          <div class="features-container">
            <div class="tab-container">
              <div class="features-tabs">
                <div 
                  v-for="tab in featureTabConfig" 
                  :key="tab.key"
                  class="tab"
                  :class="{ active: activeFeatureTab === tab.key }"
                  @click="handleFeatureTabClick(tab.key)"
                >
                  {{ tab.label }}
                </div>
              </div>

              <div class="total-features">
                Total: {{ totalFeatures }}
              </div>
            </div>

            <!-- 使用 ECharts 实现 Cell Feature 图表 -->
            <div id="cell-feature-chart" class="echarts-container" style="height: 350px;"></div>
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<style scoped>
.container {
  padding: 20px;
}

.loading-container {
  padding: 40px;
}

#title {
  font-size: 24px;
  font-weight: bold;
  color: #333;
  margin-bottom: 20px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 20px;
  align-items: stretch;
}

.dashboard-row-full {
  width: 100%;
}

.dashboard-card {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 450px;
}

.dashboard-card-full {
  height: 100%;
  display: flex;
  flex-direction: column;
  min-height: 500px;
}

.dashboard-card >>> .el-card__body {
  flex: 1;
  padding: 15px;
  display: flex;
  flex-direction: column;
}

.card-header {
  margin-bottom: 15px;
  padding: 0 15px;
  padding-top: 15px;
}

.section-title {
  font-size: 18px;
  font-weight: bold;
  color: #333;
}

/* ECharts Container */
.echarts-container {
  width: 100%;
  height: 350px;
  display: block;
  min-height: 350px;
}

.echarts-container-full {
  width: 100%;
  height: 450px;
  display: block;
  min-height: 450px;
}

.taxonomy-container,
.features-container {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  padding: 15px;
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 400px;
}

.tab-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #e6e6e6;
  padding-bottom: 8px;
  margin-bottom: 15px;
  flex-wrap: wrap;
  gap: 10px;
}

.taxonomy-tabs,
.features-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.tab {
  padding: 6px 12px;
  cursor: pointer;
  font-size: 12px;
  color: #666;
  border-bottom: 2px solid transparent;
  transition: all 0.3s ease;
  border-radius: 4px 4px 0 0;
  white-space: nowrap;
}

.tab:hover {
  color: #409eff;
  background-color: #f5f7fa;
}

.tab.active {
  color: #409eff;
  border-bottom-color: #409eff;
  font-weight: bold;
  background-color: #ecf5ff;
}

.total-taxa,
.total-features {
  background: #f5f7fa;
  padding: 6px 12px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: bold;
  color: #333;
  white-space: nowrap;
}

/* Taxonomy Chart */
.chart-container {
  margin-top: 20px;
  position: relative;
  flex: 1;
  display: flex;
  flex-direction: column;
}

/* Type Strains 饼图 */
.type-strains-pie {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 40px;
  flex: 1;
  padding: 20px;
}

.pie-svg {
  width: 200px;
  height: 200px;
  flex-shrink: 0;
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
  font-size: 24px;
  font-weight: bold;
  fill: #333;
}

.pie-label {
  font-size: 14px;
  fill: #999;
}

.pie-legend {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  color: #333;
}

.dot {
  width: 16px;
  height: 16px;
  border-radius: 50%;
  flex-shrink: 0;
}

.x-axis {
  display: flex;
  justify-content: space-between;
  padding: 0 15px;
  margin-bottom: 8px;
  font-size: 10px;
  color: #999;
}

.tick {
  text-align: center;
  width: 50px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.data-points {
  margin-top: 8px;
  flex: 1;
  overflow-y: auto;
  max-height: 300px;
}

.data-row {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.taxon-name {
  width: 150px;
  font-size: 12px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.line-container {
  flex: 1;
  position: relative;
  height: 16px;
  margin-left: 15px;
}

.horizontal-line {
  position: absolute;
  top: 50%;
  left: 0;
  right: 0;
  height: 1px;
  background-color: #e6e6e6;
  transform: translateY(-50%);
}

.data-dot {
  position: absolute;
  top: 50%;
  width: 10px;
  height: 10px;
  background-color: #409eff;
  border-radius: 50%;
  transform: translate(-50%, -50%);
  border: 2px solid #fff;
  box-shadow: 0 1px 3px rgba(0,0,0,0.1);
  transition: all 0.3s ease;
}

.data-dot:hover {
  transform: translate(-50%, -50%) scale(1.2);
  box-shadow: 0 2px 6px rgba(0,0,0,0.2);
}

.x-axis-label {
  text-align: center;
  margin-top: 15px;
  font-size: 12px;
  color: #666;
  font-weight: bold;
}

/* Cell Features Chart */
.bar-chart-container {
  margin-top: 20px;
  position: relative;
  display: flex;
  align-items: flex-end;
  height: 300px;
  padding-left: 50px;
  padding-bottom: 30px;
  padding-right: 10px;
  flex: 1;
  border-left: 1px solid #ddd;
  border-bottom: 1px solid #ddd;
}

.y-axis {
  position: absolute;
  left: -50px;
  bottom: 30px;
  top: 0;
  width: 45px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  font-size: 10px;
  color: #666;
  padding-right: 8px;
  text-align: right;
}

.y-tick {
  line-height: 1;
}

/* X轴范围显示 */
.x-axis {
  position: absolute;
  bottom: 5px;
  left: 50px;
  right: 10px;
  display: flex;
  justify-content: space-between;
  font-size: 10px;
  color: #666;
}

.x-axis .tick {
  text-align: center;
  flex: 1;
}

.x-axis-label {
  position: absolute;
  bottom: -25px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 12px;
  color: #666;
  font-weight: 500;
  white-space: nowrap;
}

.bars-area {
  flex: 1;
  height: calc(100% - 30px);
  display: flex;
  justify-content: space-around;
  align-items: flex-end;
  padding: 0 8px;
}

.bar-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  flex: 1;
  max-width: 60px;
  height: 100%;
  position: relative;
}

.bar-inner {
  width: 80%;
  max-width: 50px;
  background: linear-gradient(180deg, #409eff 0%, #66b1ff 100%);
  border-radius: 4px 4px 0 0;
  transition: all 0.3s ease;
  box-shadow: 0 2px 8px rgba(64, 158, 255, 0.3);
  margin-bottom: 4px;
}

.bar-inner:hover {
  background: linear-gradient(180deg, #66b1ff 0%, #8cc8ff 100%);
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.4);
}

.bar-dot {
  position: absolute;
  top: calc(100% - var(--bar-height, 50%) - 8px);
  left: 50%;
  transform: translateX(-50%);
  width: 12px;
  height: 12px;
  background-color: #f56c6c;
  border-radius: 50%;
  border: 2px solid #fff;
  box-shadow: 0 2px 6px rgba(245, 108, 108, 0.4);
  z-index: 2;
}

.bar-label {
  position: absolute;
  bottom: -20px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 9px;
  color: #666;
  white-space: nowrap;
  text-align: center;
}

/* Category Chart */
.category-chart-container {
  margin-top: 20px;
  flex: 1;
  overflow-y: auto;
  max-height: 300px;
}

.category-bars {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.category-bar-item {
  display: flex;
  align-items: center;
}

.category-label {
  width: 120px;
  font-size: 12px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.category-bar-container {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 8px;
}

.category-bar-inner {
  height: 16px;
  background-color: #409eff;
  border-radius: 8px;
  transition: width 0.5s ease;
}

.category-count {
  font-size: 12px;
  font-weight: bold;
  color: #333;
  min-width: 50px;
  text-align: right;
}

@media (max-width: 1200px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }
  
  .dashboard-row-full {
    width: 100%;
  }
  
  .dashboard-card-full {
    min-height: 400px;
  }
  
  .echarts-container-full {
    height: 400px;
    min-height: 400px;
  }
  
  .taxon-name,
  .category-label {
    width: 120px;
  }
  
  .bar-item {
    width: 25px;
  }
}

@media (max-width: 768px) {
  .tab-container {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }
  
  .taxonomy-tabs,
  .features-tabs {
    flex-wrap: wrap;
  }
  
  .taxon-name,
  .category-label {
    width: 100px;
    font-size: 11px;
  }
  
  .x-axis {
    font-size: 9px;
  }
  
  .tick {
    width: 40px;
  }
  
  .bar-chart-container {
    height: 250px;
  }
  
  .bar-item {
    width: 20px;
  }
  
  .bar-label {
    font-size: 9px;
  }
}
</style>

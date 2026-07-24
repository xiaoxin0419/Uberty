<script setup>
import { ref, onMounted } from 'vue'
import { getStatisticsApi } from '@/api/statistics'

const statistics = ref({
  strains: 0,
  typeStrains: 0,
  halophileStrains: 0,
  alkaliphileStrains: 0,
  domainCount: 0,
  phylumCount: 0,
  classCount: 0,
  orderCount: 0,
  familyCount: 0,
  genusCount: 0,
  speciesCount: 0
})

const loading = ref(true)

const loadStatistics = async () => {
  loading.value = true
  try {
    const result = await getStatisticsApi()
    if (result.code) {
      statistics.value = result.data
    }
  } finally {
    loading.value = false
  }
}

const getYMax = () => {
  return statistics.value.strains + 100
}

const getBarHeight = (value) => {
  return Math.round((value / getYMax()) * 100) + '%'
}

onMounted(() => {
  loadStatistics()
})
</script>

<template>
  <div class="container">
    <div id="title">Statistics</div>
    <br>

    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span class="section-title">Database Statistics</span>
        </div>
      </template>

      <el-skeleton :loading="loading" animated>
        <template #template>
          <el-skeleton-item variant="p" style="width: 100%"></el-skeleton-item>
          <el-skeleton-item variant="rect" style="height: 350px; margin-top: 20px"></el-skeleton-item>
        </template>

        <div v-if="!loading" class="stats-card">
          <div class="stats-layout">
            <!-- 左侧柱状图 -->
            <div class="chart-section">
              <div class="visual-box">
                <div class="y-axis">
                  <span>{{ getYMax() }}</span>
                  <span>{{ getYMax() / 2 }}</span>
                  <span>0</span>
                </div>
                
                <div class="bars-area">
                  <div class="bar-item">
                    <div class="bar-inner" :style="{ height: getBarHeight(statistics.strains) }"></div>
                    <span class="bar-label">Strains</span>
                    <span class="bar-value">{{ statistics.strains.toLocaleString() }}</span>
                  </div>
                  <div class="bar-item">
                    <div class="bar-inner type-strain" :style="{ height: getBarHeight(statistics.typeStrains) }"></div>
                    <span class="bar-label">Type Strains</span>
                    <span class="bar-value">{{ statistics.typeStrains.toLocaleString() }}</span>
                  </div>
                  <div class="bar-item">
                    <div class="bar-inner alkaliphile" :style="{ height: getBarHeight(statistics.alkaliphileStrains) }"></div>
                    <span class="bar-label">Alkaliphile</span>
                    <span class="bar-value">{{ statistics.alkaliphileStrains.toLocaleString() }}</span>
                  </div>
                  <div class="bar-item">
                    <div class="bar-inner halophile" :style="{ height: getBarHeight(statistics.halophileStrains) }"></div>
                    <span class="bar-label">Halophile</span>
                    <span class="bar-value">{{ statistics.halophileStrains.toLocaleString() }}</span>
                  </div>
                </div>
              </div>
            </div>

            <!-- 右侧分类统计 -->
            <div class="taxonomy-section">
              <div class="taxonomy-title">Taxonomy Classification</div>
              <div class="taxonomy-list">
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Domain</span>
                  <span class="taxonomy-value">{{ statistics.domainCount.toLocaleString() }}</span>
                </div>
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Phylum</span>
                  <span class="taxonomy-value">{{ statistics.phylumCount.toLocaleString() }}</span>
                </div>
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Class</span>
                  <span class="taxonomy-value">{{ statistics.classCount.toLocaleString() }}</span>
                </div>
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Order</span>
                  <span class="taxonomy-value">{{ statistics.orderCount.toLocaleString() }}</span>
                </div>
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Family</span>
                  <span class="taxonomy-value">{{ statistics.familyCount.toLocaleString() }}</span>
                </div>
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Genus</span>
                  <span class="taxonomy-value">{{ statistics.genusCount.toLocaleString() }}</span>
                </div>
                <div class="taxonomy-item">
                  <span class="taxonomy-label">Species</span>
                  <span class="taxonomy-value">{{ statistics.speciesCount.toLocaleString() }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-skeleton>
    </el-card>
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
  margin-bottom: 20px;
}

.card-header {
  margin-bottom: 20px;
}

.section-title {
  font-size: 20px;
  font-weight: bold;
  color: #333;
}

.stats-card {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 12px;
  padding: 30px 40px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.03);
}

.stats-layout {
  display: flex;
  gap: 60px;
  align-items: stretch;
}

.chart-section {
  flex: 2;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
}

.taxonomy-section {
  flex: 1;
  border-left: 2px solid #eee;
  padding-left: 40px;
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
}

.taxonomy-title {
  font-size: 16px;
  font-weight: bold;
  color: #333;
  margin-bottom: 20px;
  padding-bottom: 10px;
  border-bottom: 1px solid #eee;
}

.taxonomy-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.taxonomy-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f0f0;
}

.taxonomy-label {
  font-size: 14px;
  color: #666;
}

.taxonomy-value {
  font-size: 16px;
  font-weight: bold;
  color: #409eff;
}

.visual-box {
  height: 300px;
  border-left: 1px solid #eee;
  border-bottom: 1px solid #eee;
  position: relative;
  display: flex;
  align-items: flex-end;
  margin-left: 40px;
}

.y-axis {
  position: absolute;
  left: -45px;
  top: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  font-size: 12px;
  color: #999;
}

.bars-area {
  flex: 1;
  height: 100%;
  display: flex;
  justify-content: space-around;
  align-items: flex-end;
  padding: 0 10px;
}

.bar-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
  width: 20%;
  height: 100%;
}

.bar-inner {
  width: 50px;
  background-color: #d4a017;
  margin-bottom: 5px;
  border-radius: 4px 4px 0 0;
  transition: height 0.5s ease;
}

.bar-inner.type-strain {
  background-color: #409eff;
}

.bar-inner.halophile {
  background-color: #67c23a;
}

.bar-inner.alkaliphile {
  background-color: #e6a23c;
}

.bar-label {
  font-size: 12px;
  color: #666;
  font-weight: 500;
  margin-bottom: 8px;
  text-align: center;
}

.bar-value {
  font-size: 14px;
  color: #333;
  font-weight: bold;
}

@media (max-width: 768px) {
  .stats-layout {
    flex-direction: column;
  }
  
  .taxonomy-section {
    border-left: none;
    border-top: 2px solid #eee;
    padding-left: 0;
    padding-top: 20px;
  }
}
</style>

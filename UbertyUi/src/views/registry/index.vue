<script setup>
import { computed, onMounted, ref } from 'vue'
import { getTaxonomyApi } from '@/api/registry'

const loading = ref(false)
const activeLevel = ref('phylum')
const data = ref({
  totalStrains: 0,
  phylumCount: 0,
  classCount: 0,
  orderCount: 0,
  familyCount: 0,
  genusCount: 0,
  speciesCount: 0,
  phylum: [],
  classLevel: [],
  order: [],
  family: [],
  genus: [],
  species: [],
  typeStrains: []
})

const levels = computed(() => [
  { key: 'phylum', label: 'Phylum', count: data.value.phylumCount },
  { key: 'classLevel', label: 'Class', count: data.value.classCount },
  { key: 'order', label: 'Order', count: data.value.orderCount },
  { key: 'family', label: 'Family', count: data.value.familyCount },
  { key: 'genus', label: 'Genus', count: data.value.genusCount },
  { key: 'species', label: 'Species', count: data.value.speciesCount },
  { key: 'typeStrains', label: 'Type strains', count: data.value.totalStrains }
])

const currentItems = computed(() => data.value[activeLevel.value] || [])
const maxValue = computed(() => Math.max(...currentItems.value.map(item => item.value), 1))

const loadData = async () => {
  loading.value = true
  try {
    const result = await getTaxonomyApi()
    if (result.code) {
      data.value = { ...data.value, ...result.data }
    }
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<template>
  <div class="registry-page" v-loading="loading">
    <div class="page-heading">
      <div>
        <h1>Taxonomy Dashboard</h1>
        <p>All statistics are calculated from microbial_strains_pro.</p>
      </div>
      <div class="total-card">
        <span>Total strains</span>
        <strong>{{ data.totalStrains }}</strong>
      </div>
    </div>

    <div class="level-grid">
      <button
        v-for="level in levels"
        :key="level.key"
        :class="['level-card', { active: activeLevel === level.key }]"
        @click="activeLevel = level.key"
      >
        <span>{{ level.label }}</span>
        <strong>{{ level.count }}</strong>
      </button>
    </div>

    <el-card class="chart-card" shadow="never">
      <template #header>
        <div class="card-header">
          <span>{{ levels.find(level => level.key === activeLevel)?.label }} distribution</span>
          <span>{{ currentItems.length }} groups shown</span>
        </div>
      </template>

      <el-empty v-if="currentItems.length === 0" description="No data" />
      <div v-else class="bar-list">
        <div v-for="item in currentItems" :key="item.name" class="bar-row">
          <div class="bar-label" :title="item.name">{{ item.name || 'Unknown' }}</div>
          <div class="bar-track">
            <div class="bar-fill" :style="{ width: `${(item.value / maxValue) * 100}%` }"></div>
          </div>
          <div class="bar-value">{{ item.value }}</div>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped>
.registry-page {
  padding: 24px;
  min-height: 600px;
  background: #f5f7fa;
}

.page-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 24px;
}

h1 {
  margin: 0 0 8px;
  color: #1f2937;
}

.page-heading p {
  margin: 0;
  color: #6b7280;
}

.total-card {
  min-width: 150px;
  padding: 18px 22px;
  border-radius: 12px;
  color: #fff;
  background: linear-gradient(135deg, #409eff, #337ecc);
}

.total-card span,
.total-card strong {
  display: block;
}

.total-card strong {
  margin-top: 4px;
  font-size: 30px;
}

.level-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: 12px;
  margin-bottom: 20px;
}

.level-card {
  padding: 16px;
  text-align: left;
  border: 1px solid #dcdfe6;
  border-radius: 10px;
  color: #4b5563;
  background: #fff;
  cursor: pointer;
  transition: 0.2s ease;
}

.level-card strong {
  display: block;
  margin-top: 8px;
  font-size: 24px;
  color: #111827;
}

.level-card:hover,
.level-card.active {
  border-color: #409eff;
  box-shadow: 0 5px 16px rgb(64 158 255 / 15%);
}

.card-header {
  display: flex;
  justify-content: space-between;
  color: #6b7280;
}

.card-header span:first-child {
  font-weight: 600;
  color: #1f2937;
}

.bar-list {
  display: grid;
  gap: 14px;
}

.bar-row {
  display: grid;
  grid-template-columns: minmax(130px, 220px) 1fr 56px;
  align-items: center;
  gap: 12px;
}

.bar-label {
  overflow: hidden;
  color: #374151;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.bar-track {
  height: 12px;
  overflow: hidden;
  border-radius: 6px;
  background: #ebeef5;
}

.bar-fill {
  min-width: 3px;
  height: 100%;
  border-radius: 6px;
  background: linear-gradient(90deg, #79bbff, #409eff);
}

.bar-value {
  text-align: right;
  font-weight: 600;
}

@media (max-width: 700px) {
  .page-heading {
    align-items: stretch;
    flex-direction: column;
  }

  .bar-row {
    grid-template-columns: 100px 1fr 40px;
  }
}
</style>

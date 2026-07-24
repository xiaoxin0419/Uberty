<script setup>
/**
 * StrainInfo 首页组件
 */
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import Dashboard from './dashboard.vue'

const router = useRouter()

// 导航栏下拉跳转功能
const searchType = ref('basic')

const searchTypeOptions = [
  { label: 'Basic Search', value: 'basic' },
  { label: 'Advanced Search', value: 'advanced' },
  { label: 'Isolation Source', value: 'isolation' }
]

const handleNavbarSearch = () => {
  const routes = {
    'basic': '/strains',
    'advanced': '/strains/advanced-search',
    'isolation': '/strains/isolation-source-search'
  }
  
  router.push(routes[searchType.value])
}

// Hero 区域搜索
const heroSearchQuery = ref('')
const handleHeroSearch = () => {
  if (heroSearchQuery.value.trim()) {
    router.push({
      path: '/strains',
      query: { scientificName: heroSearchQuery.value.trim() }
    })
  } else {
    router.push('/strains')
  }
}

// 回车事件处理
const handleHeroKeyup = (event) => {
  if (event.key === 'Enter') {
    handleHeroSearch()
  }
}
</script>

<template>
  <div class="page-container">
    <!-- 1. 顶部导航栏 (保持不变) -->
    <header class="navbar">
      <div class="logo-area">
      </div>
      <div class="nav-actions">
        <button class="icon-btn">👤</button>
        <div class="search-bar-mini">
          <select v-model="searchType" class="search-type-select">
            <option v-for="option in searchTypeOptions" :key="option.value" :value="option.value">
              {{ option.label }}
            </option>
          </select>
          <button class="search-icon" @click="handleNavbarSearch">🔍</button>
        </div>
      </div>
    </header>

    <!-- 2. Hero 主视觉区域 (保持不变) -->
    <section class="hero-section">
      <div class="hero-overlay">
        <div class="hero-content">
          <h1 class="main-title">Welcome to<br />Halalkalibac</h1>
          
          <div class="search-card">
            <div class="card-header">
              <span class="icon">🧫</span>
              <span class="label">Microbial Strains</span>
            </div>
            <div class="input-group">
              <input 
                type="text" 
                v-model="heroSearchQuery"
                placeholder="search in database" 
                @keyup="handleHeroKeyup"
              />
              <button class="main-search-btn" @click="handleHeroSearch">🔍</button>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 3. About 关于部分 (保持不变) -->
    <section class="about-section">
      <h2 class="section-title">About <span class="arrow">→</span></h2>
      <div class="content-text">
        <p>
          <span class="highlight">Halalkalibac</span> is a standardized database specifically designed for haloalkaliphilic strains. Our core mission is to address the critical global challenge of inconsistent identifiers, naming confusion, and fragmented relational data within the field.
        </p>
        <p class="credit">
           <span class="highlight">Halalkalibac</span> has been recently developed by our newly formed young team, and we are still in the process of continuous improvement and data collection. As a small team in its early stages, we sincerely thank every partner who has shown concern and support for us, and we greatly appreciate your presence.
        </p>
      </div>
    </section>

    <!-- 4. Dashboard 图表部分 -->
    <Dashboard />

  </div>
</template>

<style scoped>
/* 基础布局保持不变 */
.page-container {
  font-family: Arial, sans-serif;
  color: #333;
  background-color: #fff;
}

.navbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding: 5px 20px;
  border-bottom: 1px solid #eee;
}

.logo-area {
  display: flex;
  align-items: center;
}

.nav-actions {
  display: flex;
  align-items: flex-start;
  gap: 2px;
}

.search-bar-mini {
  display: flex;
  border: 1px solid #ccc;
  background: white;
  align-items: stretch;
}

.search-type-select {
  border: none;
  border-right: 1px solid #ccc;
  padding: 2px 5px;
  background: transparent;
  outline: none;
  cursor: pointer;
  font-size: 11px;
  color: #666;
  min-width: 90px;
  height: auto;
}

.search-type-select option {
  padding: 2px;
}

.search-icon {
  background: #fdfdfd;
  border: none;
  border-left: 1px solid #ccc;
  padding: 0 8px;
  cursor: pointer;
  font-size: 13px;
  display: flex;
  align-items: center;
}

.icon-btn {
  background: none;
  border: none;
  font-size: 14px;
  cursor: pointer;
  padding: 0 5px;
  display: flex;
  align-items: center;
}

.icon-btn:hover {
  opacity: 0.7;
}

.hero-section {
  height: 500px;
  background-image: url('@/assets/hero-bg.jpg'); 
  background-size: cover;
  background-position: center;
  position: relative;
}

.hero-overlay {
  background: rgba(0, 0, 0, 0.3);
  height: 100%;
  display: flex;
  align-items: center;
  padding: 0 10%;
}

.main-title {
  color: white;
  font-size: 3rem;
  margin-bottom: 30px;
}

.search-card {
  background: white;
  padding: 20px;
  border-radius: 4px;
  width: 100%;
  max-width: 600px;
  box-shadow: 0 4px 10px rgba(0,0,0,0.2);
}

.input-group {
  display: flex;
  border: 1px solid #ccc;
}

.input-group input {
  flex: 1;
  padding: 10px;
  border: none;
  outline: none;
}

.main-search-btn {
  background: #fdfdfd;
  border: none;
  border-left: 1px solid #ccc;
  padding: 0 15px;
  cursor: pointer;
}

.about-section, .stats-section {
  padding: 40px 10%;
}

.section-title {
  font-size: 1.5rem;
  border-bottom: 2px solid #eec213; 
  display: inline-block;
  margin-bottom: 25px;
}

.content-text p {
  line-height: 1.6;
  color: #666;
  margin-bottom: 15px;
}

.highlight {
  color: #0056b3;
  text-decoration: underline;
}

/* --- 修复统计区域 --- */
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
}

.chart-container {
  flex: 2;
}

.chart-info {
  font-size: 13px;
  color: #aaa;
  margin-bottom: 20px;
}

.visual-box {
  height: 250px; /* 固定的图表高度 */
  border-left: 1px solid #eee;
  border-bottom: 1px solid #eee;
  position: relative;
  display: flex;
  align-items: flex-end; /* 确保内容底部对齐 */
  margin-left: 40px; /* 为Y轴留出空间 */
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
  color: #ccc;
  padding-bottom: 20px; /* 避开X轴文字 */
}

.bars-area {
  flex: 1;
  height: 100%; /* 必须撑满父容器，百分比高度才有效 */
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
  width: 12%;
  height: 100%; /* 撑满 bars-area */
}

.bar-inner {
  width: 100%;
  background-color: #d4a017; /* 黄色柱子 */
  margin-bottom: 5px;
  border-radius: 2px 2px 0 0;
}

.bar-label {
  font-size: 12px;
  color: #999;
  height: 20px; /* 固定标签高度 */
  display: flex;
  align-items: center;
}

.x-axis-title {
  text-align: center;
  font-size: 13px;
  color: #aaa;
  margin-top: 10px;
}

/* 右侧数据 */
.data-list {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.data-row {
  display: flex;
  flex-direction: column;
}

.d-label {
  font-size: 12px;
  color: #bbb;
}

.d-value {
  font-size: 18px;
  font-weight: bold;
  color: #444;
}
</style>
<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
// 导入对应的图标
import { 
  Menu, Connection, Memo, 
  Reading, QuestionFilled, Notebook, 
  User, Message, Search, Filter, Location 
} from '@element-plus/icons-vue'
import AiChat from '@/views/index/AiChat.vue'

// 如果不需要路由跳转逻辑，router 也可以移除
let router = useRouter()

// AI对话框显示状态
const showAiChat = ref(false)

// 打开AI对话框
const openAiChat = () => {
  showAiChat.value = true
}

// 关闭AI对话框
const closeAiChat = () => {
  showAiChat.value = false
}
</script>

<template>
  <div class="common-layout">
    <el-container>
      <!-- Header 区域 -->
      <el-header class="header">
        <!-- 使用 router-link 包裹 Logo 和 标题 -->
        <router-link to="/index" class="logo-link">
          <img src="@/assets/index.jpg" alt="StrainInfo Logo" class="main-logo" />
          <span class="title">Halalkalibac</span>
        </router-link>
        <!-- AI按钮 -->
        <button class="ai-btn" @click="openAiChat">🐙 AI</button>
      </el-header>
      
      <el-container>
        <!-- 左侧菜单 -->
        <el-aside width="240px" class="aside">
          <el-menu router :default-active="$route.path" class="custom-menu">
            
            <!-- 第一部分: CONTENT -->
            <div class="menu-group-title">CONTENT</div>
            <el-sub-menu index="/strains">
              <template #title>
                <div class="icon-box yellow-bg"><el-icon><Menu /></el-icon></div>
                <span>Strains</span>
              </template>
              <el-menu-item index="/strains">
                <div class="icon-box yellow-bg"><el-icon><Search /></el-icon></div>
                <span>Basic Search</span>
              </el-menu-item>
              <el-menu-item index="/strains/advanced-search">
                <div class="icon-box green-bg"><el-icon><Filter /></el-icon></div>
                <span>Advanced Search</span>
              </el-menu-item>
              <el-menu-item index="/strains/isolation-source-search">
                <div class="icon-box red-bg"><el-icon><Location /></el-icon></div>
                <span>Isolation Source Search</span>
              </el-menu-item>
            </el-sub-menu>
            <el-menu-item index="/restapi">
              <div class="icon-box red-bg"><el-icon><Connection /></el-icon></div>
              <span>Rest API</span>
            </el-menu-item>

            <el-divider />

            <!-- 第二部分: INFORMATION -->
            <div class="menu-group-title">INFORMATION</div>
            <el-menu-item index="/registry">
              <div class="icon-box yellow-bg"><el-icon><Memo /></el-icon></div>
              <span>Interactive Dashboard</span>
            </el-menu-item>
            <el-menu-item index="/statistics">
              <div class="icon-box gray-bg"><el-icon><Notebook /></el-icon></div>
              <span>Statistics</span>
            </el-menu-item>

            <el-divider />

            <!-- 第三部分: ABOUT US -->
            <div class="menu-group-title">ABOUT US</div>
            <el-menu-item index="/team">
              <div class="icon-box yellow-bg"><el-icon><User /></el-icon></div>
              <span>Team</span>
            </el-menu-item>
            <el-menu-item index="/contact">
              <div class="icon-box border-yellow"><el-icon><Message /></el-icon></div>
              <span>Contact</span>
            </el-menu-item>
            
          </el-menu>
        </el-aside>
        
        <!-- 主展示区域 -->
        <el-main>
          <router-view></router-view>
        </el-main>
      </el-container>
    </el-container>

    <!-- AI对话框 -->
    <AiChat :visible="showAiChat" @close="closeAiChat" />
  </div>
</template>

<style scoped>
/* 去掉 router-link 默认样式并实现侧边对齐 */
.logo-link {
  text-decoration: none;
  display: flex;
  align-items: center; /* 垂直居中图片和文字 */
  cursor: pointer;
}

/* Logo 图片样式 */
.main-logo {
  height: 40px;      /* 根据 Header 高度调整图片大小 */
  width: auto;
  margin-right: 12px; /* 图片和文字之间的间距 */
  border-radius: 4px; /* 如果需要圆角可以保留 */
  object-fit: contain;
}

.title {
  color: #333;
  font-size: 28px;
  font-family: Arial, sans-serif;
  font-weight: bold;
}

/* 悬停效果 */
.logo-link:hover .title {
  color: #409eff; 
}

/* 头部基础样式 */
.header {
  background-color: #ffffff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

/* AI按钮样式 */
.ai-btn {
  background: linear-gradient(135deg, #ff9500 0%, #ff6b00 100%);
  color: white;
  border: none;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  display: flex;
  align-items: center;
  gap: 5px;
  margin-left: auto;
}

.ai-btn:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(255, 149, 0, 0.4);
}

/* 整体容器布局 */
.common-layout {
  min-height: 100vh;
}

.el-container {
  min-height: calc(100vh - 60px);
}

/* 侧边栏延伸样式 */
.aside {
  background-color: #fff;
  border-right: 1px solid #eee;
  display: flex;
  flex-direction: column;
  min-height: calc(100vh - 60px);
}

.custom-menu {
  border-right: none;
  flex: 1;
}

.menu-group-title {
  padding: 20px 20px 10px 20px;
  font-size: 12px;
  font-weight: bold;
  color: #888;
  letter-spacing: 1px;
}

.el-menu-item {
  height: 50px;
  line-height: 50px;
  display: flex;
  align-items: center;
  color: #555;
}

.el-menu-item span {
  font-size: 16px;
  margin-left: 10px;
}

.icon-box {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 4px;
}

.icon-box .el-icon {
  font-size: 18px;
}

.yellow-bg { background-color: #fdf6ec; color: #e6a23c; }
.red-bg { background-color: #fef0f0; color: #f56c6c; }
.green-bg { background-color: #f0f9eb; color: #67c23a; }
.gray-bg { background-color: #f4f4f5; color: #909399; }
.border-yellow { border: 1px solid #e6a23c; color: #e6a23c; background-color: #fff; }

.el-divider {
  margin: 10px 0;
  opacity: 0.5;
}

.el-menu-item.is-active {
  background-color: #f5f7fa;
  color: #333;
  font-weight: bold;
}
</style>
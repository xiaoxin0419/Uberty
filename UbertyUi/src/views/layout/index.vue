<script setup>
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import {
  ChatDotRound,
  Coin,
  Connection,
  Cpu,
  DataAnalysis,
  House,
  Message,
  Notebook,
  User
} from '@element-plus/icons-vue'
import AiChat from '@/views/index/AiChat.vue'

const route = useRoute()
const showAiChat = ref(false)
const isHome = computed(() => route.path === '/index' || route.path === '/')
</script>

<template>
  <div v-if="isHome" class="home-shell">
    <router-view />
    <button class="home-ai-button" type="button" @click="showAiChat = true">
      <el-icon><ChatDotRound /></el-icon>
      <span>AI Assistant</span>
    </button>
  </div>

  <div v-else class="app-shell">
    <header class="app-header">
      <router-link to="/index" class="brand-link">
        <img class="brand-symbol" src="/favicon.png" alt="" aria-hidden="true" />
        <span>Uberty</span>
      </router-link>
      <button class="ai-button" type="button" @click="showAiChat = true">
        <el-icon><ChatDotRound /></el-icon>
        <span>AI Assistant</span>
      </button>
    </header>

    <div class="workspace">
      <aside class="sidebar">
        <el-menu router :default-active="route.path" class="navigation">
          <p class="menu-label">PLATFORM</p>
          <el-menu-item index="/index">
            <el-icon><House /></el-icon>
            <span>Home</span>
          </el-menu-item>
          <el-menu-item index="/strains">
            <el-icon><Coin /></el-icon>
            <span>Strain Data Center</span>
          </el-menu-item>
          <el-menu-item index="/syncom" disabled>
            <el-icon><Cpu /></el-icon>
            <span>Syncom</span>
            <small>Coming Soon</small>
          </el-menu-item>
          <el-menu-item index="/restapi">
            <el-icon><Connection /></el-icon>
            <span>API Services</span>
          </el-menu-item>

          <p class="menu-label">INSIGHTS</p>
          <el-menu-item index="/registry">
            <el-icon><DataAnalysis /></el-icon>
            <span>Taxonomy Dashboard</span>
          </el-menu-item>
          <el-menu-item index="/statistics">
            <el-icon><Notebook /></el-icon>
            <span>Statistics</span>
          </el-menu-item>

          <p class="menu-label">ABOUT</p>
          <el-menu-item index="/team">
            <el-icon><User /></el-icon>
            <span>Team</span>
          </el-menu-item>
          <el-menu-item index="/contact">
            <el-icon><Message /></el-icon>
            <span>Contact</span>
          </el-menu-item>
        </el-menu>
      </aside>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>

  <AiChat :visible="showAiChat" @close="showAiChat = false" />
</template>

<style scoped>
.home-shell {
  min-height: 100vh;
}

.home-ai-button,
.ai-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: 0;
  color: #fff;
  cursor: pointer;
}

.home-ai-button {
  position: fixed;
  top: 28px;
  right: 34px;
  z-index: 20;
  padding: 11px 16px;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 999px;
  background: rgba(8, 29, 48, 0.46);
  backdrop-filter: blur(12px);
  transition: background 0.2s ease, transform 0.2s ease;
}

.home-ai-button:hover {
  background: rgba(8, 29, 48, 0.78);
  transform: translateY(-2px);
}

.app-shell {
  min-height: 100vh;
  color: #243140;
  background: #f4f6f8;
}

.app-header {
  position: sticky;
  top: 0;
  z-index: 12;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 66px;
  padding: 0 26px;
  border-bottom: 1px solid #dce3e8;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(12px);
}

.brand-link {
  display: flex;
  align-items: center;
  gap: 11px;
  font-family: Georgia, "Times New Roman", serif;
  font-size: 26px;
  color: #123b48;
  text-decoration: none;
}

.brand-symbol {
  width: 42px;
  height: 42px;
  padding: 2px;
  object-fit: contain;
  border: 1px solid #e0e8e3;
  border-radius: 50%;
  background: #fff;
}

.ai-button {
  padding: 9px 14px;
  border-radius: 8px;
  font-weight: 600;
  background: #b86b1b;
}

.workspace {
  display: grid;
  grid-template-columns: 238px minmax(0, 1fr);
  min-height: calc(100vh - 66px);
}

.sidebar {
  border-right: 1px solid #dce3e8;
  background: #fff;
}

.navigation {
  position: sticky;
  top: 66px;
  padding: 14px 10px 28px;
  border-right: 0;
}

.menu-label {
  padding: 16px 14px 8px;
  margin: 0;
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: #9aa5af;
}

.navigation :deep(.el-menu-item) {
  height: 46px;
  margin: 3px 0;
  border-radius: 8px;
  color: #566371;
}

.navigation :deep(.el-menu-item.is-active) {
  color: #245c64;
  background: #e9f2f1;
}

.navigation small {
  padding: 3px 6px;
  margin-left: auto;
  border-radius: 999px;
  font-size: 9px;
  color: #7f8a94;
  background: #edf0f2;
}

.content {
  min-width: 0;
}

@media (max-width: 820px) {
  .workspace {
    grid-template-columns: 1fr;
  }

  .sidebar {
    display: none;
  }

  .home-ai-button span,
  .ai-button span {
    display: none;
  }

  .home-ai-button {
    top: 18px;
    right: 18px;
    width: 42px;
    height: 42px;
    padding: 0;
  }
}
</style>

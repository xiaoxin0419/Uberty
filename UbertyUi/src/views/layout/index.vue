<script setup>
import { ref } from 'vue'
import { ChatDotRound } from '@element-plus/icons-vue'
import AiChat from '@/views/index/AiChat.vue'

const showAiChat = ref(false)
</script>

<template>
  <div class="app-shell">
    <main class="content">
      <router-view />
    </main>

    <button
      class="ai-fab"
      type="button"
      aria-label="Open AI Assistant"
      @click="showAiChat = true"
    >
      <el-icon><ChatDotRound /></el-icon>
      <span class="ai-fab-label">AI Assistant</span>
    </button>

    <AiChat :visible="showAiChat" @close="showAiChat = false" />
  </div>
</template>

<style scoped>
.app-shell {
  position: relative;
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  color: #243140;
  background: #f4f6f8;
}

.content {
  flex: 1;
  width: 100%;
  min-width: 0;
}

.ai-fab {
  position: fixed;
  right: 28px;
  bottom: 28px;
  z-index: 50;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 14px 22px 14px 20px;
  border: 0;
  border-radius: 999px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.01em;
  color: #fff;
  background: linear-gradient(135deg, #b86b1b 0%, #d68a3c 100%);
  box-shadow: 0 10px 28px rgba(184, 107, 27, 0.32), 0 2px 6px rgba(15, 23, 42, 0.12);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.ai-fab:hover,
.ai-fab:focus-visible {
  transform: translateY(-2px);
  box-shadow: 0 14px 32px rgba(184, 107, 27, 0.42), 0 3px 8px rgba(15, 23, 42, 0.16);
  outline: none;
}

.ai-fab .el-icon {
  font-size: 20px;
}

@media (max-width: 640px) {
  .ai-fab {
    right: 18px;
    bottom: 18px;
    padding: 12px 18px;
    font-size: 14px;
  }
  .ai-fab-label {
    display: none;
  }
}
</style>
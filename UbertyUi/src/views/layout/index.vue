<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ChatDotRound } from '@element-plus/icons-vue'
import AiChat from '@/views/index/AiChat.vue'

const showAiChat = ref(false)

// When the page is scrolled (or fits entirely in the viewport and) the bottom
// of the document is within `RESERVE_PX` of the viewport, lift the FAB so it
// doesn't collide with whatever footer / legal text the current page renders.
const fabBottom = ref(28)
const RESERVE_PX = 140
const FAB_REST_BOTTOM = 28
const FAB_LIFTED_BOTTOM = 110

const recomputeFab = () => {
  const doc = document.documentElement
  const viewportHeight = window.innerHeight
  const docHeight = Math.max(
    doc.scrollHeight,
    document.body ? document.body.scrollHeight : 0
  )
  const distanceFromBottom = docHeight - (window.scrollY + viewportHeight)
  // distanceFromBottom is small on short pages (e.g. the home page) and
  // shrinks to 0 once you scroll all the way down a long page.
  fabBottom.value = distanceFromBottom < RESERVE_PX
    ? FAB_LIFTED_BOTTOM
    : FAB_REST_BOTTOM
}

onMounted(() => {
  recomputeFab()
  window.addEventListener('scroll', recomputeFab, { passive: true })
  window.addEventListener('resize', recomputeFab)
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', recomputeFab)
  window.removeEventListener('resize', recomputeFab)
})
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
      :style="{ bottom: fabBottom + 'px' }"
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
  transition: transform 0.2s ease, box-shadow 0.2s ease, bottom 0.25s ease;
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
    padding: 12px 18px;
    font-size: 14px;
  }
  .ai-fab-label {
    display: none;
  }
}
</style>
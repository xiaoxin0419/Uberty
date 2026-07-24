<script setup>
import { ref, nextTick, onMounted, onUnmounted } from 'vue'
import { marked } from 'marked'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['close'])

// 侧边栏宽度（默认550px，更宽的默认宽度）
const sidebarWidth = ref(550)
const MIN_WIDTH = 450
const MAX_WIDTH = 1000
const isResizing = ref(false)

// 开始拖拽调整大小
const startResize = (e) => {
  isResizing.value = true
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

// 拖拽中
const handleResize = (e) => {
  if (!isResizing.value) return
  
  // 计算新宽度（从右侧边缘开始计算）
  const newWidth = window.innerWidth - e.clientX
  
  // 限制在最小和最大宽度之间
  if (newWidth >= MIN_WIDTH && newWidth <= MAX_WIDTH) {
    sidebarWidth.value = newWidth
  }
}

// 结束拖拽
const stopResize = () => {
  if (isResizing.value) {
    isResizing.value = false
    document.body.style.cursor = ''
    document.body.style.userSelect = ''
  }
}

// 添加/移除全局事件监听
onMounted(() => {
  document.addEventListener('mousemove', handleResize)
  document.addEventListener('mouseup', stopResize)
})

onUnmounted(() => {
  document.removeEventListener('mousemove', handleResize)
  document.removeEventListener('mouseup', stopResize)
})

// 对话消息列表
const messages = ref([
  {
    role: 'assistant',
    content: 'Hello! I am your AI assistant for Halalkalibac. How can I help you today?'
  }
])

// 用户输入
const userInput = ref('')
// 加载状态
const isLoading = ref(false)
// 消息列表引用
const messagesContainer = ref(null)

// 发送消息
const sendMessage = async () => {
  if (!userInput.value.trim() || isLoading.value) return

  const message = userInput.value.trim()
  userInput.value = ''

  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: message
  })

  // 滚动到底部
  await nextTick()
  scrollToBottom()

  // 发送请求
  isLoading.value = true
  try {
    const response = await fetch('http://localhost:8080/api/ai/chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({ message })
    })

    const data = await response.json()
    
    // 添加AI回复
    messages.value.push({
      role: 'assistant',
      content: data.reply || 'Sorry, I could not understand that.'
    })
  } catch (error) {
    console.error('Error:', error)
    messages.value.push({
      role: 'assistant',
      content: 'Sorry, an error occurred. Please try again.'
    })
  }

  isLoading.value = false
  await nextTick()
  scrollToBottom()
}

// 滚动到底部
const scrollToBottom = () => {
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

// 按Enter发送
const handleKeyup = (event) => {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    sendMessage()
  }
}

// 关闭对话框
const closeDialog = () => {
  emit('close')
}

// 处理遮罩层点击 - 拖拽时不关闭
const handleOverlayClick = (e) => {
  // 只有点击遮罩层本身且不在拖拽状态时才关闭
  if (e.target === e.currentTarget && !isResizing.value) {
    closeDialog()
  }
}

// 渲染Markdown，并添加链接在新标签页打开
const renderMarkdown = (content) => {
  const html = marked(content)
  // 为所有链接添加 target="_blank" 和 rel="noopener noreferrer"
  return html.replace(/<a /g, '<a target="_blank" rel="noopener noreferrer" ')
}

// 清空对话
const clearConversation = async () => {
  try {
    await fetch('http://localhost:8080/api/ai/clear', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      },
      body: JSON.stringify({})
    })
    
    // 清空本地消息列表
    messages.value = [
      {
        role: 'assistant',
        content: 'Conversation history cleared. How can I help you?'
      }
    ]
  } catch (error) {
    console.error('Error clearing conversation:', error)
  }
}
</script>

<template>
  <div v-if="visible" class="ai-chat-overlay" @mousedown="handleOverlayClick">
    <div class="ai-chat-container" :style="{ width: sidebarWidth + 'px' }" @mousedown.stop>
      <!-- 拖拽调整大小的手柄 -->
      <div class="resize-handle" @mousedown="startResize" title="拖拽调整宽度"></div>
      
      <!-- 头部 -->
      <div class="chat-header">
        <div class="header-left">
          <span class="ai-icon">🐙</span>
          <span class="ai-title">AI Assistant</span>
        </div>
        <div class="header-actions">
          <button class="clear-btn" @click="clearConversation" title="Clear conversation">🗑️</button>
          <button class="close-btn" @click="closeDialog">×</button>
        </div>
      </div>

      <!-- 消息列表 -->
      <div class="chat-messages" ref="messagesContainer">
        <div
          v-for="(msg, index) in messages"
          :key="index"
          :class="['message', msg.role]"
        >
          <div class="message-avatar">
            {{ msg.role === 'user' ? '👤' : '🐙' }}
          </div>
          <div class="message-content" v-html="renderMarkdown(msg.content)"></div>
        </div>
        <div v-if="isLoading" class="message assistant">
          <div class="message-avatar">🐙</div>
          <div class="message-content loading">
            <span class="dot"></span>
            <span class="dot"></span>
            <span class="dot"></span>
          </div>
        </div>
      </div>

      <!-- 输入框 -->
      <div class="chat-input">
        <textarea
          v-model="userInput"
          placeholder="Type your message..."
          @keyup="handleKeyup"
          :disabled="isLoading"
          rows="2"
        ></textarea>
        <button 
          class="send-btn" 
          @click="sendMessage" 
          :disabled="isLoading || !userInput.trim()"
        >
          Send
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.ai-chat-overlay {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: 9999;
  background: rgba(0, 0, 0, 0.3);
}

.ai-chat-container {
  position: fixed;
  right: 0;
  top: 0;
  width: 550px;
  height: 100vh;
  background: white;
  box-shadow: -2px 0 20px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  animation: slideIn 0.3s ease;
  z-index: 10000;
}

/* 拖拽调整大小的手柄 */
.resize-handle {
  position: absolute;
  left: 0;
  top: 0;
  width: 6px;
  height: 100%;
  cursor: col-resize;
  background: transparent;
  z-index: 10001;
  transition: background 0.2s;
}

.resize-handle:hover,
.resize-handle:active {
  background: #ff9500;
}

/* 拖拽时的视觉指示 */
.resize-handle::before {
  content: '';
  position: absolute;
  left: 2px;
  top: 50%;
  transform: translateY(-50%);
  width: 2px;
  height: 40px;
  background: #ddd;
  border-radius: 1px;
  opacity: 0;
  transition: opacity 0.2s;
}

.resize-handle:hover::before,
.resize-handle:active::before {
  opacity: 1;
  background: white;
}

@keyframes slideIn {
  from {
    transform: translateX(100%);
  }
  to {
    transform: translateX(0);
  }
}

.chat-header {
  padding: 15px 20px;
  background: linear-gradient(135deg, #ff9500 0%, #ff6b00 100%);
  color: white;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 5px;
}

.clear-btn {
  background: none;
  border: none;
  font-size: 18px;
  cursor: pointer;
  padding: 5px;
  border-radius: 50%;
  transition: background 0.2s;
}

.clear-btn:hover {
  background: rgba(255, 255, 255, 0.2);
}

.ai-icon {
  font-size: 24px;
}

.ai-title {
  font-size: 18px;
  font-weight: 600;
}

.close-btn {
  background: none;
  border: none;
  color: white;
  font-size: 28px;
  cursor: pointer;
  padding: 0;
  width: 30px;
  height: 30px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  transition: background 0.2s;
}

.close-btn:hover {
  background: rgba(255, 255, 255, 0.2);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px 25px 20px 20px;
  display: flex;
  flex-direction: column;
  gap: 15px;
  width: 100%;
  min-width: 0;
  box-sizing: border-box;
}

.message {
  display: flex;
  gap: 10px;
  width: 100%;
  align-items: flex-start;
  box-sizing: border-box;
}

.message.user {
  flex-direction: row-reverse;
  justify-content: flex-start;
}

.message-avatar {
  font-size: 24px;
  flex-shrink: 0;
  width: 32px;
  min-width: 32px;
  max-width: 32px;
  text-align: center;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: visible;
  position: relative;
  z-index: 1;
}

/* 用户消息的头像向右偏移，避免被截断 */
.message.user .message-avatar {
  margin-right: -5px;
  padding-left: 5px;
}

.message-content {
  padding: 12px 16px;
  border-radius: 12px;
  line-height: 1.6;
  word-wrap: break-word;
  overflow-wrap: break-word;
  max-width: calc(100% - 50px);
  min-width: 0;
  flex: 0 1 auto;
}

.message-content :deep(h1),
.message-content :deep(h2),
.message-content :deep(h3) {
  margin: 12px 0 8px 0;
  font-weight: 600;
}

.message-content :deep(p) {
  margin: 8px 0;
}

.message-content :deep(ul),
.message-content :deep(ol) {
  margin: 8px 0;
  padding-left: 20px;
}

.message-content :deep(li) {
  margin: 4px 0;
}

.message-content :deep(a) {
  color: #ff9500;
  text-decoration: none;
  font-weight: 500;
}

.message-content :deep(a:hover) {
  text-decoration: underline;
}

.message-content :deep(hr) {
  border: none;
  border-top: 1px solid #ddd;
  margin: 12px 0;
}

.message-content :deep(strong) {
  font-weight: 600;
  color: #333;
}

.message-content {
  flex: 1;
  min-width: 0;
  max-width: calc(100% - 60px);
  box-sizing: border-box;
}

.message.user .message-content {
  background: #ff9500;
  color: white;
  border-bottom-right-radius: 2px;
}

.message.assistant .message-content {
  background: #f1f3f5;
  color: #333;
  border-bottom-left-radius: 2px;
}

.message-content.loading {
  display: flex;
  gap: 4px;
  padding: 15px 20px;
}

.dot {
  width: 8px;
  height: 8px;
  background: #999;
  border-radius: 50%;
  animation: bounce 1.4s infinite ease-in-out both;
}

.dot:nth-child(1) {
  animation-delay: -0.32s;
}

.dot:nth-child(2) {
  animation-delay: -0.16s;
}

@keyframes bounce {
  0%, 80%, 100% {
    transform: scale(0);
  }
  40% {
    transform: scale(1);
  }
}

.chat-input {
  padding: 15px 20px;
  border-top: 1px solid #eee;
  display: flex;
  gap: 10px;
  align-items: flex-end;
  width: 100%;
}

.chat-input textarea {
  flex: 1;
  padding: 10px 15px;
  border: 1px solid #ddd;
  border-radius: 8px;
  resize: none;
  font-family: inherit;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.chat-input textarea:focus {
  border-color: #ff9500;
}

.chat-input textarea:disabled {
  background: #f5f5f5;
}

.send-btn {
  padding: 10px 20px;
  background: #ff9500;
  color: white;
  border: none;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.2s;
}

.send-btn:hover:not(:disabled) {
  background: #ff6b00;
}

.send-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}
</style>

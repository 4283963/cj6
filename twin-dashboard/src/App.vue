<template>
  <div class="app-root">
    <router-view />
    
    <transition name="slide-up">
      <div v-if="errorVisible" class="global-error-bar" :class="'error-' + errorLevel">
        <span class="error-icon">{{ errorIcon }}</span>
        <span class="error-message">{{ errorMessage }}</span>
        <button class="error-close" @click="closeError">✕</button>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const errorVisible = ref(false)
const errorMessage = ref('')
const errorLevel = ref('info')
const errorIcon = ref('ℹ️')
let errorTimer = null

const errorIcons = {
  info: 'ℹ️',
  warning: '⚠️',
  error: '❌'
}

function showError(message, level = 'error', duration = 5000) {
  errorMessage.value = message
  errorLevel.value = level
  errorIcon.value = errorIcons[level] || errorIcons.error
  errorVisible.value = true
  
  if (errorTimer) {
    clearTimeout(errorTimer)
  }
  
  if (duration > 0) {
    errorTimer = setTimeout(() => {
      errorVisible.value = false
    }, duration)
  }
}

function closeError() {
  errorVisible.value = false
  if (errorTimer) {
    clearTimeout(errorTimer)
    errorTimer = null
  }
}

function handleAppError(event) {
  const { error, info } = event.detail || {}
  console.error('捕获到应用错误:', error, info)
  
  let message = '系统运行异常，请刷新页面重试'
  if (error && error.message) {
    message = error.message
  }
  
  showError(`页面异常: ${message}`, 'error', 8000)
}

function handleUnhandledRejection(event) {
  console.warn('未处理的 Promise 异常:', event.reason)
  const message = event.reason?.message || '数据请求失败，请检查网络连接'
  showError(message, 'warning', 4000)
}

onMounted(() => {
  window.addEventListener('app-error', handleAppError)
  window.addEventListener('unhandledrejection', handleUnhandledRejection)
})

onBeforeUnmount(() => {
  window.removeEventListener('app-error', handleAppError)
  window.removeEventListener('unhandledrejection', handleUnhandledRejection)
  if (errorTimer) {
    clearTimeout(errorTimer)
  }
})
</script>

<style>
.app-root {
  width: 100%;
  height: 100%;
}

.global-error-bar {
  position: fixed;
  top: 20px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 20px;
  background: rgba(15, 20, 35, 0.95);
  border-radius: 8px;
  z-index: 9999;
  backdrop-filter: blur(10px);
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.4);
  max-width: 90vw;
}

.error-error {
  border: 1px solid rgba(255, 68, 68, 0.4);
}

.error-warning {
  border: 1px solid rgba(255, 170, 0, 0.4);
}

.error-info {
  border: 1px solid rgba(0, 170, 255, 0.4);
}

.error-icon {
  font-size: 18px;
}

.error-message {
  color: #e0eeff;
  font-size: 14px;
  max-width: 500px;
  word-break: break-all;
}

.error-close {
  width: 24px;
  height: 24px;
  border: none;
  background: rgba(255, 255, 255, 0.1);
  border-radius: 4px;
  color: #8899aa;
  font-size: 12px;
  cursor: pointer;
  flex-shrink: 0;
}

.error-close:hover {
  background: rgba(255, 255, 255, 0.2);
  color: #ffffff;
}

.slide-up-enter-active,
.slide-up-leave-active {
  transition: all 0.3s ease;
}

.slide-up-enter-from {
  opacity: 0;
  transform: translate(-50%, -20px);
}

.slide-up-leave-to {
  opacity: 0;
  transform: translate(-50%, -20px);
}
</style>

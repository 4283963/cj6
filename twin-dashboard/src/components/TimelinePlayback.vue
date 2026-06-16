<template>
  <div class="timeline-panel">
    <div class="timeline-header">
      <div class="mode-switch">
        <button 
          class="mode-btn" 
          :class="{ active: !isPlaybackMode }"
          @click="switchToRealtime"
        >
          📡 实时监控
        </button>
        <button 
          class="mode-btn" 
          :class="{ active: isPlaybackMode }"
          @click="switchToPlayback"
        >
          ⏮️ 历史回放
        </button>
      </div>
      
      <div v-if="isPlaybackMode" class="playback-status">
        <span class="status-badge" :class="{ playing: isPlaying }">
          {{ isPlaying ? '▶ 回放中' : '⏸ 已暂停' }}
        </span>
        <span class="speed-badge">{{ playbackSpeed }}x 倍速</span>
      </div>
    </div>

    <div v-if="isPlaybackMode" class="playback-controls">
      <div class="date-selector">
        <label>日期:</label>
        <input 
          type="date" 
          v-model="selectedDate" 
          @change="onDateChange"
          class="date-input"
        />
        <div class="quick-dates">
          <button @click="setQuickDate(-1)">昨天</button>
          <button @click="setQuickDate(-3)">3天前</button>
          <button @click="setQuickDate(-7)">一周前</button>
        </div>
      </div>

      <div class="time-range">
        <div class="time-label">
          <span>时间段:</span>
          <span class="time-display">{{ formatTime(rangeStart) }} - {{ formatTime(rangeEnd) }}</span>
          <span class="duration-badge">时长 {{ formatDuration(rangeEnd - rangeStart) }}</span>
        </div>
        <div class="range-slider-container">
          <div class="range-track">
            <div 
              class="range-fill" 
              :style="{ 
                left: (rangeStart / 86400000 * 100) + '%',
                width: ((rangeEnd - rangeStart) / 86400000 * 100) + '%'
              }"
            ></div>
            <div 
              class="range-handle range-handle-start"
              :style="{ left: (rangeStart / 86400000 * 100) + '%' }"
              @mousedown="startDrag('start', $event)"
            ></div>
            <div 
              class="range-handle range-handle-end"
              :style="{ left: (rangeEnd / 86400000 * 100) + '%' }"
              @mousedown="startDrag('end', $event)"
            ></div>
            <div 
              class="playhead"
              :style="{ left: (currentPlayTime / 86400000 * 100) + '%' }"
              v-if="isPlaying || currentPlayTime > rangeStart"
            >
              <div class="playhead-line"></div>
              <div class="playhead-dot"></div>
            </div>
          </div>
          <div class="time-marks">
            <span v-for="hour in timeMarks" :key="hour" class="time-mark">
              {{ String(hour).padStart(2, '0') }}:00
            </span>
          </div>
        </div>
      </div>

      <div class="playback-toolbar">
        <div class="left-controls">
          <button class="tool-btn" @click="skipBackward" title="快退10秒">
            ⏪
          </button>
          <button class="play-btn" @click="togglePlay" :class="{ playing: isPlaying }">
            {{ isPlaying ? '⏸' : '▶' }}
          </button>
          <button class="tool-btn" @click="skipForward" title="快进10秒">
            ⏩
          </button>
        </div>

        <div class="speed-controls">
          <span class="speed-label">倍速:</span>
          <button 
            v-for="speed in speedOptions" 
            :key="speed"
            class="speed-btn"
            :class="{ active: playbackSpeed === speed }"
            @click="setSpeed(speed)"
          >
            {{ speed }}x
          </button>
        </div>

        <div class="current-time">
          <span class="time-label-text">当前时间:</span>
          <span class="time-value">{{ formatFullTime(currentPlayTime) }}</span>
        </div>

        <div class="right-controls">
          <button class="tool-btn" @click="jumpToStart" title="回到开始">
            ⏮
          </button>
          <button class="tool-btn" @click="jumpToEnd" title="跳到结尾">
            ⏭
          </button>
        </div>
      </div>

      <div class="timeline-events" v-if="events && events.length > 0">
        <div class="events-title">⚠️ 关键事件</div>
        <div class="events-timeline">
          <div 
            v-for="(event, index) in displayEvents" 
            :key="index"
            class="event-marker"
            :class="'event-' + event.level"
            :style="{ left: ((event.timestamp - dayStart) / 86400000 * 100) + '%' }"
            :title="event.message + ' - ' + formatFullTime(event.timestamp)"
          ></div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'

const props = defineProps({
  isPlaybackMode: {
    type: Boolean,
    default: false
  },
  events: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['mode-change', 'play', 'pause', 'seek', 'speed-change', 'range-change'])

const selectedDate = ref('')
const rangeStart = ref(0)
const rangeEnd = ref(0)
const currentPlayTime = ref(0)
const isPlaying = ref(false)
const playbackSpeed = ref(10)
const speedOptions = [1, 2, 5, 10, 30]
const timeMarks = [0, 4, 8, 12, 16, 20, 24]

let animationFrame = null
let lastTimestamp = 0
let isDragging = false
let dragType = null

const dayStart = computed(() => {
  const date = new Date(selectedDate.value)
  date.setHours(0, 0, 0, 0)
  return date.getTime()
})

const displayEvents = computed(() => {
  return (props.events || []).filter(e => 
    e.timestamp >= rangeStart.value && e.timestamp <= rangeEnd.value
  ).slice(0, 20)
})

function initDefaultRange() {
  const now = new Date()
  selectedDate.value = formatDate(now)
  
  const start = new Date(now)
  start.setHours(14, 0, 0, 0)
  const end = new Date(now)
  end.setHours(15, 0, 0, 0)
  
  rangeStart.value = start.getTime()
  rangeEnd.value = end.getTime()
  currentPlayTime.value = rangeStart.value
}

function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatTime(timestamp) {
  const date = new Date(timestamp)
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  return `${hours}:${minutes}`
}

function formatFullTime(timestamp) {
  if (!timestamp) return '--:--:--'
  const date = new Date(timestamp)
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${hours}:${minutes}:${seconds}`
}

function formatDuration(ms) {
  const totalSeconds = Math.floor(ms / 1000)
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  if (hours > 0) {
    return `${hours}小时${minutes}分钟`
  }
  return `${minutes}分钟`
}

function setQuickDate(daysOffset) {
  const date = new Date()
  date.setDate(date.getDate() + daysOffset)
  selectedDate.value = formatDate(date)
  onDateChange()
}

function onDateChange() {
  const start = new Date(selectedDate.value)
  start.setHours(14, 0, 0, 0)
  const end = new Date(selectedDate.value)
  end.setHours(15, 0, 0, 0)
  
  rangeStart.value = start.getTime()
  rangeEnd.value = end.getTime()
  currentPlayTime.value = rangeStart.value
  
  emit('range-change', {
    startTime: rangeStart.value,
    endTime: rangeEnd.value,
    date: selectedDate.value
  })
}

function switchToRealtime() {
  stopPlayback()
  emit('mode-change', { mode: 'realtime' })
}

function switchToPlayback() {
  emit('mode-change', { mode: 'playback' })
}

function togglePlay() {
  if (isPlaying.value) {
    pausePlayback()
  } else {
    startPlayback()
  }
}

function startPlayback() {
  if (currentPlayTime.value >= rangeEnd.value) {
    currentPlayTime.value = rangeStart.value
  }
  isPlaying.value = true
  lastTimestamp = performance.now()
  emit('play', { currentTime: currentPlayTime.value, speed: playbackSpeed.value })
  animate()
}

function pausePlayback() {
  isPlaying.value = false
  if (animationFrame) {
    cancelAnimationFrame(animationFrame)
    animationFrame = null
  }
  emit('pause', { currentTime: currentPlayTime.value })
}

function stopPlayback() {
  isPlaying.value = false
  if (animationFrame) {
    cancelAnimationFrame(animationFrame)
    animationFrame = null
  }
}

function animate() {
  if (!isPlaying.value) return
  
  const now = performance.now()
  const deltaReal = now - lastTimestamp
  lastTimestamp = now
  
  const deltaPlayback = deltaReal * playbackSpeed.value
  currentPlayTime.value += deltaPlayback
  
  if (currentPlayTime.value >= rangeEnd.value) {
    currentPlayTime.value = rangeEnd.value
    isPlaying.value = false
    emit('pause', { currentTime: currentPlayTime.value })
    return
  }
  
  emit('seek', { currentTime: currentPlayTime.value })
  animationFrame = requestAnimationFrame(animate)
}

function setSpeed(speed) {
  playbackSpeed.value = speed
  emit('speed-change', { speed })
}

function skipBackward() {
  currentPlayTime.value = Math.max(rangeStart.value, currentPlayTime.value - 10000)
  emit('seek', { currentTime: currentPlayTime.value })
}

function skipForward() {
  currentPlayTime.value = Math.min(rangeEnd.value, currentPlayTime.value + 10000)
  emit('seek', { currentTime: currentPlayTime.value })
}

function jumpToStart() {
  currentPlayTime.value = rangeStart.value
  emit('seek', { currentTime: currentPlayTime.value })
}

function jumpToEnd() {
  currentPlayTime.value = rangeEnd.value
  emit('seek', { currentTime: currentPlayTime.value })
}

function startDrag(type, event) {
  isDragging = true
  dragType = type
  event.preventDefault()
  
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', endDrag)
}

function onDrag(event) {
  if (!isDragging) return
  
  const track = document.querySelector('.range-track')
  if (!track) return
  
  const rect = track.getBoundingClientRect()
  const ratio = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width))
  const time = dayStart.value + ratio * 86400000
  
  if (dragType === 'start') {
    rangeStart.value = Math.min(time, rangeEnd.value - 60000)
    currentPlayTime.value = rangeStart.value
  } else if (dragType === 'end') {
    rangeEnd.value = Math.max(time, rangeStart.value + 60000)
  }
}

function endDrag() {
  isDragging = false
  dragType = null
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', endDrag)
  
  emit('range-change', {
    startTime: rangeStart.value,
    endTime: rangeEnd.value,
    date: selectedDate.value
  })
}

onMounted(() => {
  initDefaultRange()
})

onBeforeUnmount(() => {
  stopPlayback()
  if (isDragging) {
    document.removeEventListener('mousemove', onDrag)
    document.removeEventListener('mouseup', endDrag)
  }
})

watch(() => props.isPlaybackMode, (newVal) => {
  if (!newVal) {
    stopPlayback()
  }
})

defineExpose({
  getCurrentTime: () => currentPlayTime.value,
  getRange: () => ({ start: rangeStart.value, end: rangeEnd.value })
})
</script>

<style scoped>
.timeline-panel {
  background: rgba(15, 20, 35, 0.95);
  border-bottom: 1px solid rgba(100, 150, 255, 0.2);
  backdrop-filter: blur(10px);
  padding: 12px 20px;
}

.timeline-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.mode-switch {
  display: flex;
  gap: 8px;
}

.mode-btn {
  padding: 8px 16px;
  background: rgba(100, 150, 255, 0.1);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 6px;
  color: #778899;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.mode-btn:hover {
  background: rgba(100, 150, 255, 0.2);
  color: #aaccff;
}

.mode-btn.active {
  background: rgba(0, 170, 255, 0.25);
  border-color: rgba(0, 170, 255, 0.5);
  color: #66ccff;
}

.playback-status {
  display: flex;
  gap: 10px;
  align-items: center;
}

.status-badge {
  padding: 4px 12px;
  background: rgba(255, 170, 0, 0.15);
  border: 1px solid rgba(255, 170, 0, 0.3);
  border-radius: 12px;
  font-size: 12px;
  color: #ffaa00;
}

.status-badge.playing {
  background: rgba(0, 221, 136, 0.15);
  border-color: rgba(0, 221, 136, 0.3);
  color: #00dd88;
  animation: pulse 1.5s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.speed-badge {
  padding: 4px 10px;
  background: rgba(100, 150, 255, 0.15);
  border: 1px solid rgba(100, 150, 255, 0.3);
  border-radius: 12px;
  font-size: 12px;
  color: #66ccff;
  font-weight: 600;
}

.playback-controls {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.date-selector {
  display: flex;
  align-items: center;
  gap: 12px;
}

.date-selector label {
  font-size: 13px;
  color: #778899;
}

.date-input {
  padding: 6px 12px;
  background: rgba(30, 40, 60, 0.8);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 6px;
  color: #aaccff;
  font-size: 13px;
  cursor: pointer;
}

.quick-dates {
  display: flex;
  gap: 6px;
}

.quick-dates button {
  padding: 4px 10px;
  background: rgba(100, 150, 255, 0.1);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 4px;
  color: #778899;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-dates button:hover {
  background: rgba(100, 150, 255, 0.2);
  color: #aaccff;
}

.time-range {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.time-label {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: #778899;
}

.time-display {
  color: #aaccff;
  font-weight: 600;
  font-family: 'Monaco', 'Consolas', monospace;
}

.duration-badge {
  padding: 2px 8px;
  background: rgba(100, 150, 255, 0.15);
  border-radius: 10px;
  font-size: 11px;
  color: #66ccff;
}

.range-slider-container {
  position: relative;
  padding: 0 8px;
}

.range-track {
  position: relative;
  height: 8px;
  background: rgba(50, 60, 80, 0.5);
  border-radius: 4px;
  cursor: pointer;
}

.range-fill {
  position: absolute;
  top: 0;
  height: 100%;
  background: linear-gradient(90deg, rgba(0, 170, 255, 0.5), rgba(0, 221, 136, 0.5));
  border-radius: 4px;
}

.range-handle {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  width: 16px;
  height: 16px;
  background: #66ccff;
  border: 2px solid #fff;
  border-radius: 50%;
  cursor: grab;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.3);
  z-index: 10;
}

.range-handle:hover {
  background: #88ddff;
  transform: translate(-50%, -50%) scale(1.1);
}

.range-handle:active {
  cursor: grabbing;
}

.playhead {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  z-index: 15;
}

.playhead-line {
  position: absolute;
  left: 50%;
  top: -30px;
  width: 2px;
  height: 80px;
  background: #ff4444;
  transform: translateX(-50%);
  box-shadow: 0 0 8px rgba(255, 68, 68, 0.5);
}

.playhead-dot {
  width: 12px;
  height: 12px;
  background: #ff4444;
  border-radius: 50%;
  box-shadow: 0 0 10px rgba(255, 68, 68, 0.8);
}

.time-marks {
  display: flex;
  justify-content: space-between;
  margin-top: 6px;
  padding: 0 4px;
}

.time-mark {
  font-size: 10px;
  color: #556677;
  font-family: 'Monaco', 'Consolas', monospace;
}

.playback-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 4px;
}

.left-controls, .right-controls {
  display: flex;
  gap: 8px;
  align-items: center;
}

.play-btn {
  width: 40px;
  height: 40px;
  background: linear-gradient(135deg, #00aaff, #00dd88);
  border: none;
  border-radius: 50%;
  color: #fff;
  font-size: 16px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0, 170, 255, 0.3);
  transition: all 0.2s;
}

.play-btn:hover {
  transform: scale(1.05);
  box-shadow: 0 6px 16px rgba(0, 170, 255, 0.4);
}

.play-btn.playing {
  background: linear-gradient(135deg, #ff6644, #ffaa00);
  box-shadow: 0 4px 12px rgba(255, 102, 68, 0.3);
}

.tool-btn {
  width: 32px;
  height: 32px;
  background: rgba(100, 150, 255, 0.1);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 6px;
  color: #aaccff;
  font-size: 14px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.tool-btn:hover {
  background: rgba(100, 150, 255, 0.2);
  border-color: rgba(100, 150, 255, 0.4);
}

.speed-controls {
  display: flex;
  align-items: center;
  gap: 6px;
}

.speed-label {
  font-size: 12px;
  color: #778899;
}

.speed-btn {
  padding: 4px 10px;
  background: rgba(100, 150, 255, 0.1);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 4px;
  color: #778899;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}

.speed-btn:hover {
  background: rgba(100, 150, 255, 0.2);
  color: #aaccff;
}

.speed-btn.active {
  background: rgba(0, 170, 255, 0.25);
  border-color: rgba(0, 170, 255, 0.5);
  color: #66ccff;
}

.current-time {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.time-label-text {
  font-size: 10px;
  color: #556677;
}

.time-value {
  font-size: 16px;
  font-weight: 600;
  color: #e0eeff;
  font-family: 'Monaco', 'Consolas', monospace;
}

.timeline-events {
  margin-top: 4px;
  padding-top: 8px;
  border-top: 1px solid rgba(100, 150, 255, 0.1);
}

.events-title {
  font-size: 11px;
  color: #778899;
  margin-bottom: 6px;
}

.events-timeline {
  position: relative;
  height: 16px;
}

.event-marker {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  width: 8px;
  height: 8px;
  border-radius: 50%;
  cursor: pointer;
}

.event-warning {
  background: #ffaa00;
  box-shadow: 0 0 6px rgba(255, 170, 0, 0.6);
}

.event-error {
  background: #ff4444;
  box-shadow: 0 0 6px rgba(255, 68, 68, 0.6);
  animation: blink 1s ease-in-out infinite;
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}
</style>

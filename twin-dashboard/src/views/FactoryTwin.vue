<template>
  <div class="factory-twin">
    <header class="dashboard-header">
      <div class="header-left">
        <h1>🏭 注塑机数字孪生看板</h1>
        <span class="machine-id">{{ machineStatus?.machineId || 'INJ-MACHINE-001' }}</span>
      </div>
      <div class="header-right">
        <div class="status-badge" :class="statusClass">
          <span class="status-dot"></span>
          {{ statusText }}
        </div>
        <div class="last-update">
          <span>最后更新:</span>
          <span class="update-time">{{ lastUpdateText }}</span>
        </div>
      </div>
    </header>

    <TimelinePlayback
      ref="timelineRef"
      :is-playback-mode="isPlaybackMode"
      :events="timelineEvents"
      @mode-change="handleModeChange"
      @play="handlePlaybackPlay"
      @pause="handlePlaybackPause"
      @seek="handlePlaybackSeek"
      @speed-change="handleSpeedChange"
      @range-change="handleRangeChange"
    />

    <div class="dashboard-content">
      <aside class="left-panel">
        <DataPanel 
          title="🌡️ 温度传感器" 
          :sensors="machineStatus?.temperatureSensors || {}"
          type="temperature"
          :status="tempStatus"
        />
        <DataPanel 
          title="⚡ 油压传感器" 
          :sensors="machineStatus?.pressureSensors || {}"
          type="pressure"
          :status="pressureStatus"
        />
      </aside>

      <main class="main-view">
        <div ref="sceneContainer" class="scene-container"></div>
        
        <div class="view-controls">
          <button class="ctrl-btn" @click="resetCamera" title="重置视角">
            🎯 重置
          </button>
          <button class="ctrl-btn" @click="toggleAutoRotate" :class="{ active: autoRotate }" title="自动旋转">
            🔄 旋转
          </button>
        </div>

        <TempLegend 
          class="temp-legend"
          :minTemp="20" 
          :maxTemp="200" 
        />
      </main>

      <aside class="right-panel">
        <DataPanel 
          title="📳 振动传感器" 
          :sensors="machineStatus?.vibrationSensors || {}"
          type="vibration"
          :status="vibrationStatus"
        />
        
        <div class="info-card">
          <h4>📊 设备信息</h4>
          <div class="info-row">
            <span class="info-label">设备名称</span>
            <span class="info-value">{{ machineStatus?.machineName || '-' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">设备状态</span>
            <span class="info-value" :class="statusClass">{{ statusText }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">温度传感器</span>
            <span class="info-value">{{ tempSensorCount }} 个</span>
          </div>
          <div class="info-row">
            <span class="info-label">压力传感器</span>
            <span class="info-value">{{ pressureSensorCount }} 个</span>
          </div>
          <div class="info-row">
            <span class="info-label">振动传感器</span>
            <span class="info-value">{{ vibrationSensorCount }} 个</span>
          </div>
          <div class="info-row">
            <span class="info-label">刷新频率</span>
            <span class="info-value">2 秒/次</span>
          </div>
        </div>

        <div class="info-card">
          <h4>⚠️ 告警信息</h4>
          <div class="alarm-list">
            <div v-if="alarms.length === 0" class="no-alarm">
              ✓ 暂无告警，运行正常
            </div>
            <div 
              v-for="(alarm, index) in alarms" 
              :key="index"
              class="alarm-item"
              :class="'alarm-' + alarm.level"
            >
              <span class="alarm-icon">{{ alarm.icon }}</span>
              <span class="alarm-text">{{ alarm.text }}</span>
            </div>
          </div>
        </div>
      </aside>
    </div>

    <HistoryChartModal
      v-if="historyModalVisible"
      :visible="historyModalVisible"
      :title="historyModalTitle"
      :sensor-type="historySensorType"
      :machine-id="machineStatus?.machineId"
      @close="closeHistoryModal"
    />

    <div v-if="clickTipVisible" class="click-tip">
      💡 点击3D模型上的发光区域，查看历史数据曲线
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { getMachineStatus, getPlaybackSnapshot } from '../api/telemetry.js'
import { InjectionMachineScene } from '../components/InjectionMachineScene.js'
import DataPanel from '../components/DataPanel.vue'
import TempLegend from '../components/TempLegend.vue'
import HistoryChartModal from '../components/HistoryChartModal.vue'
import TimelinePlayback from '../components/TimelinePlayback.vue'

const sceneContainer = ref(null)
const timelineRef = ref(null)
const machineStatus = ref(null)
const autoRotate = ref(false)
const isPlaybackMode = ref(false)
const historyModalVisible = ref(false)
const historyModalTitle = ref('历史数据曲线')
const historySensorType = ref('temperature')
const clickTipVisible = ref(true)

const playbackData = ref(null)
const playbackStartTime = ref(0)
const playbackEndTime = ref(0)
const playbackSpeed = ref(10)
const isPlaying = ref(false)

const timelineEvents = computed(() => {
  return playbackData.value?.events || []
})

let scene = null
let dataFetchInterval = null
let tipTimer = null
let playbackFetchTimer = null

const statusClass = computed(() => {
  if (!machineStatus.value) return 'status-unknown'
  const status = machineStatus.value.status
  if (status === 'running') return 'status-running'
  if (status === 'warning') return 'status-warning'
  if (status === 'error') return 'status-error'
  return 'status-unknown'
})

const statusText = computed(() => {
  if (!machineStatus.value) return '加载中...'
  const status = machineStatus.value.status
  if (status === 'running') return '运行中'
  if (status === 'warning') return '警告'
  if (status === 'error') return '故障'
  return '未知'
})

const lastUpdateText = computed(() => {
  if (!machineStatus.value?.lastUpdateTime) return '-'
  const date = new Date(machineStatus.value.lastUpdateTime)
  return date.toLocaleTimeString('zh-CN', { hour12: false })
})

const tempSensorCount = computed(() => {
  return Object.keys(machineStatus.value?.temperatureSensors || {}).length
})

const pressureSensorCount = computed(() => {
  return Object.keys(machineStatus.value?.pressureSensors || {}).length
})

const vibrationSensorCount = computed(() => {
  return Object.keys(machineStatus.value?.vibrationSensors || {}).length
})

const tempStatus = computed(() => {
  const sensors = machineStatus.value?.temperatureSensors || {}
  let hasWarning = false
  for (const key in sensors) {
    const s = sensors[key]
    const ratio = (s.value - s.minValue) / (s.maxValue - s.minValue)
    if (ratio > 0.85) return 'error'
    if (ratio > 0.7) hasWarning = true
  }
  return hasWarning ? 'warning' : 'normal'
})

const pressureStatus = computed(() => {
  const sensors = machineStatus.value?.pressureSensors || {}
  let hasWarning = false
  for (const key in sensors) {
    const s = sensors[key]
    const ratio = (s.value - s.minValue) / (s.maxValue - s.minValue)
    if (ratio > 0.85) return 'error'
    if (ratio > 0.7) hasWarning = true
  }
  return hasWarning ? 'warning' : 'normal'
})

const vibrationStatus = computed(() => {
  const sensors = machineStatus.value?.vibrationSensors || {}
  let hasWarning = false
  for (const key in sensors) {
    const s = sensors[key]
    const ratio = (s.value - s.minValue) / (s.maxValue - s.minValue)
    if (ratio > 0.8) return 'error'
    if (ratio > 0.6) hasWarning = true
  }
  return hasWarning ? 'warning' : 'normal'
})

const alarms = computed(() => {
  const list = []
  const sensors = machineStatus.value?.temperatureSensors || {}
  
  for (const key in sensors) {
    const s = sensors[key]
    const ratio = (s.value - s.minValue) / (s.maxValue - s.minValue)
    if (ratio > 0.85) {
      list.push({
        level: 'error',
        icon: '🔥',
        text: `${s.sensorName} 温度过高 (${s.value.toFixed(1)}°C)`
      })
    } else if (ratio > 0.7) {
      list.push({
        level: 'warning',
        icon: '⚠️',
        text: `${s.sensorName} 温度偏高 (${s.value.toFixed(1)}°C)`
      })
    }
  }
  
  return list.slice(0, 5)
})

function initScene() {
  if (sceneContainer.value) {
    scene = new InjectionMachineScene(sceneContainer.value, {
      onZoneClick: handleZoneClick
    })
  }
}

function handleZoneClick(zoneInfo) {
  console.log('点击了温度区域:', zoneInfo)
  historyModalTitle.value = `${zoneInfo.sensorName} - 历史温度曲线`
  historySensorType.value = 'temperature'
  historyModalVisible.value = true
  
  if (clickTipVisible.value) {
    clickTipVisible.value = false
  }
}

function openVibrationHistory() {
  historyModalTitle.value = '振动传感器 - 历史曲线'
  historySensorType.value = 'vibration'
  historyModalVisible.value = true
}

function closeHistoryModal() {
  historyModalVisible.value = false
}

function handleModeChange({ mode }) {
  isPlaybackMode.value = mode === 'playback'
  
  if (isPlaybackMode.value) {
    stopRealtimeData()
    startPlaybackMode()
  } else {
    stopPlaybackMode()
    startRealtimeData()
  }
}

function handlePlaybackPlay({ currentTime, speed }) {
  isPlaying.value = true
  playbackSpeed.value = speed
  startPlaybackFetch()
}

function handlePlaybackPause({ currentTime }) {
  isPlaying.value = false
  stopPlaybackFetch()
  fetchPlaybackSnapshot(currentTime)
}

function handlePlaybackSeek({ currentTime }) {
  fetchPlaybackSnapshot(currentTime)
}

function handleSpeedChange({ speed }) {
  playbackSpeed.value = speed
}

function handleRangeChange({ startTime, endTime, date }) {
  playbackStartTime.value = startTime
  playbackEndTime.value = endTime
  fetchPlaybackSnapshot(startTime)
}

function startRealtimeData() {
  if (dataFetchInterval) return
  dataFetchInterval = setInterval(() => {
    fetchData()
  }, 2000)
  fetchData()
}

function stopRealtimeData() {
  if (dataFetchInterval) {
    clearInterval(dataFetchInterval)
    dataFetchInterval = null
  }
}

function startPlaybackMode() {
  if (playbackStartTime.value && playbackEndTime.value) {
    fetchPlaybackSnapshot(playbackStartTime.value)
  }
}

function stopPlaybackMode() {
  stopPlaybackFetch()
  isPlaying.value = false
  playbackData.value = null
}

function startPlaybackFetch() {
  stopPlaybackFetch()
  
  const interval = 200 / playbackSpeed.value
  
  playbackFetchTimer = setInterval(() => {
    if (!isPlaying.value) return
    
    const currentTime = timelineRef.value?.getCurrentTime?.() || playbackStartTime.value
    fetchPlaybackSnapshot(currentTime)
  }, interval)
}

function stopPlaybackFetch() {
  if (playbackFetchTimer) {
    clearInterval(playbackFetchTimer)
    playbackFetchTimer = null
  }
}

async function fetchPlaybackSnapshot(timestamp) {
  try {
    const params = {
      timestamp: Math.floor(timestamp),
      startTime: playbackStartTime.value,
      endTime: playbackEndTime.value
    }
    
    const response = await getPlaybackSnapshot(params)
    const data = response.data
    
    if (data && data.sensors) {
      playbackData.value = data
      updatePlaybackDisplay(data)
    }
  } catch (error) {
    console.warn('获取回放数据失败，使用模拟数据:', error.message)
    generateMockPlaybackData(timestamp)
  }
}

function generateMockPlaybackData(timestamp) {
  const sensors = {}
  const progress = (timestamp - playbackStartTime.value) / (playbackEndTime.value - playbackStartTime.value || 1)
  
  const tempSensors = [
    { id: 'temp_barrel_1', name: '料筒温度-1区', base: 120, range: 30 },
    { id: 'temp_barrel_2', name: '料筒温度-2区', base: 150, range: 25 },
    { id: 'temp_barrel_3', name: '料筒温度-3区', base: 175, range: 20 },
    { id: 'temp_nozzle', name: '喷嘴温度', base: 185, range: 15 },
    { id: 'temp_mold_1', name: '模具温度-前模', base: 75, range: 20 },
    { id: 'temp_mold_2', name: '模具温度-后模', base: 80, range: 15 },
    { id: 'temp_hydraulic_oil', name: '液压油温度', base: 50, range: 25 },
    { id: 'temp_motor', name: '电机温度', base: 65, range: 30 }
  ]
  
  const pressureSensors = [
    { id: 'pressure_injection', name: '注射压力', base: 180, range: 80 },
    { id: 'pressure_holding', name: '保压压力', base: 120, range: 50 },
    { id: 'pressure_back', name: '背压', base: 40, range: 30 },
    { id: 'pressure_clamp', name: '合模压力', base: 200, range: 70 }
  ]
  
  const vibrationSensors = [
    { id: 'vibration_injection_unit', name: '注射单元振动', base: 8, range: 10 },
    { id: 'vibration_clamp_unit', name: '合模单元振动', base: 10, range: 12 },
    { id: 'vibration_hydraulic_pump', name: '液压泵振动', base: 15, range: 15 },
    { id: 'vibration_motor', name: '电机振动', base: 12, range: 12 }
  ]
  
  const allSensors = [...tempSensors, ...pressureSensors, ...vibrationSensors]
  
  allSensors.forEach(s => {
    const wave = Math.sin(progress * Math.PI * 4 + s.id.length) * s.range * 0.5
    const trend = progress > 0.6 && progress < 0.8 ? s.range * 0.8 : 0
    const random = (Math.random() - 0.5) * s.range * 0.2
    
    const value = s.base + wave + trend + random
    const minVal = s.base - s.range * 0.5
    const maxVal = s.base + s.range * 1.5
    
    sensors[s.id] = {
      sensorId: s.id,
      sensorName: s.name,
      sensorType: s.id.startsWith('temp_') ? 'temperature' : s.id.startsWith('pressure_') ? 'pressure' : 'vibration',
      value: Math.max(minVal, Math.min(maxVal, value)),
      unit: s.id.startsWith('temp_') ? '°C' : s.id.startsWith('pressure_') ? 'bar' : 'mm/s',
      minValue: minVal,
      maxValue: maxVal,
      avgValue: s.base,
      status: value > maxVal * 0.85 ? 'error' : value > maxVal * 0.7 ? 'warning' : 'normal'
    }
  })
  
  const mockData = {
    machineId: 'INJ-MACHINE-001',
    startTime: playbackStartTime.value,
    endTime: playbackEndTime.value,
    currentTime: timestamp,
    speed: playbackSpeed.value,
    isPlaying: isPlaying.value,
    sensors,
    events: []
  }
  
  playbackData.value = mockData
  updatePlaybackDisplay(mockData)
}

function updatePlaybackDisplay(data) {
  if (!data || !data.sensors) return
  
  const sensors = data.sensors
  
  const tempSensors = {}
  const pressureSensors = {}
  const vibrationSensors = {}
  
  for (const [key, sensor] of Object.entries(sensors)) {
    if (key.startsWith('temp_')) {
      tempSensors[key] = sensor
    } else if (key.startsWith('pressure_')) {
      pressureSensors[key] = sensor
    } else if (key.startsWith('vibration_')) {
      vibrationSensors[key] = sensor
    }
  }
  
  if (!machineStatus.value) {
    machineStatus.value = {}
  }
  
  machineStatus.value = {
    ...machineStatus.value,
    machineId: data.machineId || machineStatus.value.machineId,
    machineName: data.machineId ? `注塑机 ${data.machineId}` : machineStatus.value.machineName,
    status: data.events && data.events.some(e => e.level === 'error') ? 'warning' : 'running',
    temperatureSensors: tempSensors,
    pressureSensors: pressureSensors,
    vibrationSensors: vibrationSensors,
    lastUpdateTime: data.currentTime || Date.now()
  }
  
  if (scene) {
    scene.updatePlaybackData(sensors)
  }
}

async function fetchData() {
  try {
    const response = await getMachineStatus()
    machineStatus.value = response.data
    
    if (scene && response.data.temperatureSensors) {
      const tempData = {}
      for (const [key, sensor] of Object.entries(response.data.temperatureSensors)) {
        tempData[key] = sensor.value
      }
      scene.updateTemperatureData(tempData)
    }
  } catch (error) {
    console.error('获取设备状态失败:', error)
    generateMockData()
  }
}

function generateMockData() {
  const mockData = {
    machineId: 'INJ-MACHINE-001',
    machineName: '注塑机 INJ-MACHINE-001',
    status: 'running',
    temperatureSensors: {
      temp_barrel_1: { sensorId: 'temp_barrel_1', sensorName: '料筒温度-1区', value: 120 + Math.random() * 20, unit: '°C', minValue: 20, maxValue: 200 },
      temp_barrel_2: { sensorId: 'temp_barrel_2', sensorName: '料筒温度-2区', value: 150 + Math.random() * 20, unit: '°C', minValue: 20, maxValue: 200 },
      temp_barrel_3: { sensorId: 'temp_barrel_3', sensorName: '料筒温度-3区', value: 175 + Math.random() * 15, unit: '°C', minValue: 20, maxValue: 200 },
      temp_nozzle: { sensorId: 'temp_nozzle', sensorName: '喷嘴温度', value: 185 + Math.random() * 10, unit: '°C', minValue: 20, maxValue: 200 },
      temp_mold_1: { sensorId: 'temp_mold_1', sensorName: '模具温度-前模', value: 75 + Math.random() * 15, unit: '°C', minValue: 20, maxValue: 200 },
      temp_mold_2: { sensorId: 'temp_mold_2', sensorName: '模具温度-后模', value: 80 + Math.random() * 10, unit: '°C', minValue: 20, maxValue: 200 },
      temp_hydraulic_oil: { sensorId: 'temp_hydraulic_oil', sensorName: '液压油温度', value: 50 + Math.random() * 10, unit: '°C', minValue: 20, maxValue: 200 },
      temp_motor: { sensorId: 'temp_motor', sensorName: '电机温度', value: 65 + Math.random() * 15, unit: '°C', minValue: 20, maxValue: 200 }
    },
    pressureSensors: {
      pressure_injection: { sensorId: 'pressure_injection', sensorName: '注射压力', value: 180 + Math.random() * 50, unit: 'bar', minValue: 0, maxValue: 300 },
      pressure_holding: { sensorId: 'pressure_holding', sensorName: '保压压力', value: 120 + Math.random() * 40, unit: 'bar', minValue: 0, maxValue: 300 },
      pressure_back: { sensorId: 'pressure_back', sensorName: '背压', value: 40 + Math.random() * 20, unit: 'bar', minValue: 0, maxValue: 300 },
      pressure_clamp: { sensorId: 'pressure_clamp', sensorName: '合模压力', value: 200 + Math.random() * 60, unit: 'bar', minValue: 0, maxValue: 300 }
    },
    vibrationSensors: {
      vibration_injection_unit: { sensorId: 'vibration_injection_unit', sensorName: '注射单元振动', value: 8 + Math.random() * 5, unit: 'mm/s', minValue: 0, maxValue: 50 },
      vibration_clamp_unit: { sensorId: 'vibration_clamp_unit', sensorName: '合模单元振动', value: 10 + Math.random() * 6, unit: 'mm/s', minValue: 0, maxValue: 50 },
      vibration_hydraulic_pump: { sensorId: 'vibration_hydraulic_pump', sensorName: '液压泵振动', value: 15 + Math.random() * 8, unit: 'mm/s', minValue: 0, maxValue: 50 },
      vibration_motor: { sensorId: 'vibration_motor', sensorName: '电机振动', value: 12 + Math.random() * 6, unit: 'mm/s', minValue: 0, maxValue: 50 }
    },
    lastUpdateTime: Date.now()
  }
  machineStatus.value = mockData
  
  if (scene) {
    const tempData = {}
    for (const [key, sensor] of Object.entries(mockData.temperatureSensors)) {
      tempData[key] = sensor.value
    }
    scene.updateTemperatureData(tempData)
  }
}

function resetCamera() {
  if (scene && scene.camera) {
    scene.camera.position.set(12, 8, 12)
    scene.controls.target.set(0, 2, 0)
    scene.controls.update()
  }
}

function toggleAutoRotate() {
  autoRotate.value = !autoRotate.value
  if (scene) {
    scene.setAutoRotate(autoRotate.value)
  }
}

onMounted(() => {
  initScene()
  startRealtimeData()
  
  tipTimer = setTimeout(() => {
    clickTipVisible.value = false
  }, 5000)
})

onUnmounted(() => {
  stopRealtimeData()
  stopPlaybackMode()
  
  if (tipTimer) {
    clearTimeout(tipTimer)
    tipTimer = null
  }
  if (scene) {
    scene.dispose()
    scene = null
  }
})
</script>

<style scoped>
.factory-twin {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #0a0e1a 0%, #1a1f35 100%);
}

.dashboard-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 24px;
  background: rgba(15, 20, 35, 0.9);
  border-bottom: 1px solid rgba(100, 150, 255, 0.2);
  backdrop-filter: blur(10px);
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.header-left h1 {
  font-size: 20px;
  font-weight: 600;
  color: #e0eeff;
  margin: 0;
}

.machine-id {
  padding: 4px 12px;
  background: rgba(0, 170, 255, 0.15);
  border: 1px solid rgba(0, 170, 255, 0.3);
  border-radius: 20px;
  font-size: 12px;
  color: #66ccff;
  font-family: 'Monaco', 'Consolas', monospace;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 24px;
}

.status-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 16px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 500;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #00ff88;
  box-shadow: 0 0 8px #00ff88;
  animation: pulse 2s ease-in-out infinite;
}

.status-running {
  background: rgba(0, 255, 136, 0.15);
  color: #00ff88;
  border: 1px solid rgba(0, 255, 136, 0.3);
}

.status-warning {
  background: rgba(255, 170, 0, 0.15);
  color: #ffaa00;
  border: 1px solid rgba(255, 170, 0, 0.3);
}

.status-warning .status-dot {
  background: #ffaa00;
  box-shadow: 0 0 8px #ffaa00;
}

.status-error {
  background: rgba(255, 68, 68, 0.15);
  color: #ff4444;
  border: 1px solid rgba(255, 68, 68, 0.3);
}

.status-error .status-dot {
  background: #ff4444;
  box-shadow: 0 0 8px #ff4444;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.last-update {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  font-size: 12px;
  color: #778899;
}

.update-time {
  font-size: 14px;
  color: #aaccff;
  font-family: 'Monaco', 'Consolas', monospace;
}

.dashboard-content {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.left-panel, .right-panel {
  width: 300px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow-y: auto;
}

.left-panel::-webkit-scrollbar,
.right-panel::-webkit-scrollbar {
  width: 6px;
}

.left-panel::-webkit-scrollbar-thumb,
.right-panel::-webkit-scrollbar-thumb {
  background: rgba(100, 150, 255, 0.3);
  border-radius: 3px;
}

.main-view {
  flex: 1;
  position: relative;
}

.scene-container {
  width: 100%;
  height: 100%;
}

.view-controls {
  position: absolute;
  top: 16px;
  right: 16px;
  display: flex;
  gap: 8px;
  z-index: 10;
}

.ctrl-btn {
  padding: 8px 16px;
  background: rgba(15, 20, 35, 0.85);
  border: 1px solid rgba(100, 150, 255, 0.3);
  border-radius: 6px;
  color: #aaccff;
  font-size: 13px;
  cursor: pointer;
  backdrop-filter: blur(10px);
  transition: all 0.3s ease;
}

.ctrl-btn:hover {
  background: rgba(100, 150, 255, 0.2);
  border-color: rgba(100, 150, 255, 0.5);
}

.ctrl-btn.active {
  background: rgba(0, 170, 255, 0.25);
  border-color: rgba(0, 170, 255, 0.5);
  color: #66ccff;
}

.temp-legend {
  position: absolute;
  bottom: 20px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 10;
  width: 300px;
}

.info-card {
  background: rgba(15, 20, 35, 0.85);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 8px;
  padding: 16px;
  backdrop-filter: blur(10px);
}

.info-card h4 {
  font-size: 14px;
  font-weight: 600;
  color: #aaccff;
  margin: 0 0 12px 0;
  padding-bottom: 8px;
  border-bottom: 1px solid rgba(100, 150, 255, 0.15);
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
  font-size: 12px;
}

.info-label {
  color: #778899;
}

.info-value {
  color: #c0d8ee;
  font-weight: 500;
}

.alarm-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.no-alarm {
  padding: 12px;
  text-align: center;
  color: #00dd88;
  font-size: 13px;
  background: rgba(0, 221, 136, 0.1);
  border-radius: 6px;
}

.alarm-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 10px;
  border-radius: 6px;
  font-size: 12px;
}

.alarm-warning {
  background: rgba(255, 170, 0, 0.15);
  border-left: 3px solid #ffaa00;
}

.alarm-error {
  background: rgba(255, 68, 68, 0.15);
  border-left: 3px solid #ff4444;
}

.alarm-icon {
  font-size: 14px;
}

.alarm-text {
  color: #e0eeff;
}

.click-tip {
  position: fixed;
  bottom: 30px;
  left: 50%;
  transform: translateX(-50%);
  padding: 12px 24px;
  background: rgba(0, 170, 255, 0.15);
  border: 1px solid rgba(0, 170, 255, 0.4);
  border-radius: 24px;
  color: #66ccff;
  font-size: 14px;
  z-index: 100;
  animation: fadeInUp 0.5s ease, pulse 2s ease-in-out infinite 0.5s;
  backdrop-filter: blur(10px);
}

@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translate(-50%, 20px);
  }
  to {
    opacity: 1;
    transform: translate(-50%, 0);
  }
}

@keyframes pulse {
  0%, 100% {
    box-shadow: 0 0 10px rgba(0, 170, 255, 0.3);
  }
  50% {
    box-shadow: 0 0 20px rgba(0, 170, 255, 0.6);
  }
}
</style>

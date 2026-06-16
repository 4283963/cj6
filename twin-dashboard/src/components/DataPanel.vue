<template>
  <div class="data-panel">
    <div class="panel-header">
      <h3>{{ title }}</h3>
      <span class="status-indicator" :class="statusClass"></span>
    </div>
    
    <div class="sensor-list">
      <div 
        v-for="(sensor, key) in sensors" 
        :key="key"
        class="sensor-item"
      >
        <div class="sensor-info">
          <span class="sensor-name">{{ sensor.sensorName || key }}</span>
          <span class="sensor-value" :style="{ color: getValueColor(sensor) }">
            {{ sensor.value?.toFixed(1) }} {{ sensor.unit }}
          </span>
        </div>
        <div class="sensor-bar">
          <div 
            class="sensor-bar-fill"
            :style="{
              width: getBarWidth(sensor) + '%',
              background: getBarGradient(sensor)
            }"
          ></div>
        </div>
        <div class="sensor-range">
          <span>{{ sensor.minValue?.toFixed(0) }}</span>
          <span>{{ sensor.maxValue?.toFixed(0) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: {
    type: String,
    required: true
  },
  sensors: {
    type: Object,
    required: true
  },
  type: {
    type: String,
    default: 'temperature'
  },
  status: {
    type: String,
    default: 'normal'
  }
})

const statusClass = computed(() => ({
  'status-normal': props.status === 'normal',
  'status-warning': props.status === 'warning',
  'status-error': props.status === 'error'
}))

function getValueColor(sensor) {
  if (!sensor || sensor.value === undefined) return '#8899aa'
  
  const min = sensor.minValue || 0
  const max = sensor.maxValue || 100
  const ratio = (sensor.value - min) / (max - min)
  
  if (ratio > 0.8) return '#ff4444'
  if (ratio > 0.6) return '#ffaa00'
  if (ratio > 0.3) return '#00dd88'
  return '#00aaff'
}

function getBarWidth(sensor) {
  if (!sensor || sensor.value === undefined) return 0
  
  const min = sensor.minValue || 0
  const max = sensor.maxValue || 100
  const ratio = (sensor.value - min) / (max - min)
  
  return Math.max(0, Math.min(100, ratio * 100))
}

function getBarGradient(sensor) {
  if (props.type === 'temperature') {
    return 'linear-gradient(90deg, #0066ff, #00ddff, #00ff88, #ffaa00, #ff3333)'
  } else if (props.type === 'pressure') {
    return 'linear-gradient(90deg, #00aaff, #00ff88, #ffaa00, #ff4444)'
  } else {
    return 'linear-gradient(90deg, #00dd88, #ffcc00, #ff6600)'
  }
}
</script>

<style scoped>
.data-panel {
  background: rgba(15, 20, 35, 0.85);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 8px;
  padding: 16px;
  backdrop-filter: blur(10px);
}

.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  padding-bottom: 10px;
  border-bottom: 1px solid rgba(100, 150, 255, 0.15);
}

.panel-header h3 {
  font-size: 16px;
  font-weight: 600;
  color: #aaccff;
  margin: 0;
}

.status-indicator {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #00ff88;
  box-shadow: 0 0 8px #00ff88;
}

.status-warning {
  background: #ffaa00;
  box-shadow: 0 0 8px #ffaa00;
}

.status-error {
  background: #ff4444;
  box-shadow: 0 0 8px #ff4444;
}

.sensor-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sensor-item {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.sensor-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.sensor-name {
  font-size: 12px;
  color: #8899aa;
}

.sensor-value {
  font-size: 14px;
  font-weight: 600;
  font-family: 'Monaco', 'Consolas', monospace;
}

.sensor-bar {
  height: 6px;
  background: rgba(50, 60, 80, 0.5);
  border-radius: 3px;
  overflow: hidden;
}

.sensor-bar-fill {
  height: 100%;
  border-radius: 3px;
  transition: width 0.5s ease;
}

.sensor-range {
  display: flex;
  justify-content: space-between;
  font-size: 10px;
  color: #556677;
}
</style>

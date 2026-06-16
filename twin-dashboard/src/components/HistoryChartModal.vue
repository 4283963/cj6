<template>
  <div v-if="visible" class="modal-mask" @click.self="handleClose">
    <div class="modal-container">
      <div class="modal-header">
        <h3>{{ title }}</h3>
        <button class="close-btn" @click="handleClose">✕</button>
      </div>
      
      <div class="modal-body">
        <div v-if="loading" class="loading-state">
          <div class="loading-spinner"></div>
          <p>加载数据中...</p>
        </div>
        
        <div v-else-if="error" class="error-state">
          <div class="error-icon">⚠️</div>
          <p class="error-text">{{ errorMessage }}</p>
          <button class="retry-btn" @click="fetchData">重新加载</button>
        </div>
        
        <div v-else-if="isEmpty" class="empty-state">
          <div class="empty-icon">📊</div>
          <p class="empty-text">暂无数据</p>
          <p class="empty-desc">该传感器当前时段内没有采集到数据</p>
          <p class="empty-tip">可能原因：传感器离线 | 设备停机 | 时间范围过大</p>
        </div>
        
        <div v-else ref="chartRef" class="chart-container"></div>
      </div>
      
      <div v-if="!isEmpty && !loading && !error" class="modal-footer">
        <div class="time-range">
          <span>时间范围:</span>
          <select v-model="selectedMinutes" @change="fetchData" class="time-select">
            <option :value="5">最近 5 分钟</option>
            <option :value="15">最近 15 分钟</option>
            <option :value="30">最近 30 分钟</option>
            <option :value="60">最近 1 小时</option>
            <option :value="180">最近 3 小时</option>
          </select>
        </div>
        <div class="stats-info">
          <span class="stat-item">
            <span class="stat-label">数据点:</span>
            <span class="stat-value">{{ totalDataPoints }}</span>
          </span>
          <span class="stat-item">
            <span class="stat-label">最小值:</span>
            <span class="stat-value stat-min">{{ minValue?.toFixed(2) }} {{ unit }}</span>
          </span>
          <span class="stat-item">
            <span class="stat-label">最大值:</span>
            <span class="stat-value stat-max">{{ maxValue?.toFixed(2) }} {{ unit }}</span>
          </span>
          <span class="stat-item">
            <span class="stat-label">平均值:</span>
            <span class="stat-value stat-avg">{{ avgValue?.toFixed(2) }} {{ unit }}</span>
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'
import { getTelemetryHistoryGrouped } from '../api/telemetry.js'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  },
  title: {
    type: String,
    default: '历史数据曲线'
  },
  sensorType: {
    type: String,
    default: 'vibration'
  },
  machineId: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['close'])

const chartRef = ref(null)
let chartInstance = null

const loading = ref(false)
const error = ref(false)
const errorMessage = ref('')
const selectedMinutes = ref(30)
const historyData = ref(null)

const isEmpty = computed(() => {
  if (!historyData.value || !historyData.value.sensors) return true
  const sensors = historyData.value.sensors
  const sensorKeys = Object.keys(sensors)
  if (sensorKeys.length === 0) return true
  
  let hasData = false
  for (const key of sensorKeys) {
    const sensor = sensors[key]
    if (sensor && sensor.dataPoints && sensor.dataPoints.length > 0) {
      hasData = true
      break
    }
  }
  return !hasData
})

const totalDataPoints = computed(() => {
  if (!historyData.value || !historyData.value.sensors) return 0
  let total = 0
  for (const key in historyData.value.sensors) {
    total += historyData.value.sensors[key]?.dataCount || 0
  }
  return total
})

const unit = computed(() => {
  if (!historyData.value || !historyData.value.sensors) return ''
  const firstKey = Object.keys(historyData.value.sensors)[0]
  return firstKey ? historyData.value.sensors[firstKey]?.unit || '' : ''
})

const minValue = computed(() => {
  if (!historyData.value || !historyData.value.sensors) return null
  let min = null
  for (const key in historyData.value.sensors) {
    const val = historyData.value.sensors[key]?.minValue
    if (val !== undefined && val !== null) {
      if (min === null || val < min) min = val
    }
  }
  return min
})

const maxValue = computed(() => {
  if (!historyData.value || !historyData.value.sensors) return null
  let max = null
  for (const key in historyData.value.sensors) {
    const val = historyData.value.sensors[key]?.maxValue
    if (val !== undefined && val !== null) {
      if (max === null || val > max) max = val
    }
  }
  return max
})

const avgValue = computed(() => {
  if (!historyData.value || !historyData.value.sensors) return null
  let sum = 0
  let count = 0
  for (const key in historyData.value.sensors) {
    const val = historyData.value.sensors[key]?.avgValue
    if (val !== undefined && val !== null) {
      sum += val
      count++
    }
  }
  return count > 0 ? sum / count : null
})

const colors = [
  '#00dd88', '#ffaa00', '#ff6644', '#00aaff',
  '#cc66ff', '#ff66aa', '#66ffcc', '#ffcc00'
]

function initChart() {
  if (!chartRef.value) return
  
  chartInstance = echarts.init(chartRef.value, 'dark')
  
  window.addEventListener('resize', handleResize)
}

function handleResize() {
  if (chartInstance) {
    chartInstance.resize()
  }
}

function renderChart() {
  if (!chartInstance || !historyData.value || !historyData.value.sensors) return
  
  const sensors = historyData.value.sensors
  const sensorKeys = Object.keys(sensors)
  
  if (sensorKeys.length === 0) return
  
  const series = []
  const legendData = []
  
  sensorKeys.forEach((key, index) => {
    const sensor = sensors[key]
    if (!sensor || !sensor.dataPoints || sensor.dataPoints.length === 0) {
      return
    }
    
    const data = sensor.dataPoints.map(p => [p.timestamp, p.value])
    
    legendData.push(sensor.sensorName || key)
    series.push({
      name: sensor.sensorName || key,
      type: 'line',
      smooth: true,
      symbol: 'none',
      sampling: 'lttb',
      lineStyle: {
        width: 2,
        color: colors[index % colors.length]
      },
      areaStyle: {
        opacity: 0.1,
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: colors[index % colors.length] },
          { offset: 1, color: 'rgba(0,0,0,0)' }
        ])
      },
      data: data
    })
  })
  
  if (series.length === 0) {
    return
  }
  
  const option = {
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'cross',
        label: {
          backgroundColor: '#2a3040'
        }
      },
      backgroundColor: 'rgba(15, 20, 35, 0.95)',
      borderColor: 'rgba(100, 150, 255, 0.3)',
      textStyle: {
        color: '#e0eeff'
      },
      formatter: function(params) {
        if (!params || params.length === 0) return ''
        let result = `<div style="font-weight:bold;margin-bottom:6px;">${formatTime(params[0].axisValue)}</div>`
        params.forEach(param => {
          result += `<div style="display:flex;align-items:center;gap:8px;margin:4px 0;">
            <span style="display:inline-block;width:10px;height:10px;border-radius:50%;background:${param.color};"></span>
            <span>${param.seriesName}:</span>
            <span style="font-weight:bold;">${param.value[1]?.toFixed(2) || '-'}</span>
          </div>`
        })
        return result
      }
    },
    legend: {
      data: legendData,
      top: 0,
      textStyle: {
        color: '#aaccff'
      },
      type: 'scroll'
    },
    grid: {
      left: '3%',
      right: '3%',
      bottom: '3%',
      top: '15%',
      containLabel: true
    },
    xAxis: {
      type: 'time',
      axisLabel: {
        color: '#778899',
        formatter: function(value) {
          return formatTimeShort(value)
        }
      },
      axisLine: {
        lineStyle: {
          color: '#2a3450'
        }
      },
      splitLine: {
        show: true,
        lineStyle: {
          color: 'rgba(100, 150, 255, 0.1)'
        }
      }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        color: '#778899'
      },
      axisLine: {
        show: false
      },
      splitLine: {
        lineStyle: {
          color: 'rgba(100, 150, 255, 0.1)'
        }
      }
    },
    dataZoom: [
      {
        type: 'inside',
        start: 0,
        end: 100
      },
      {
        type: 'slider',
        start: 0,
        end: 100,
        height: 20,
        bottom: 5,
        borderColor: 'transparent',
        backgroundColor: 'rgba(100, 150, 255, 0.1)',
        fillerColor: 'rgba(100, 150, 255, 0.2)',
        handleStyle: {
          color: '#66ccff'
        },
        textStyle: {
          color: '#778899'
        }
      }
    ],
    series: series
  }
  
  try {
    chartInstance.setOption(option, true)
  } catch (e) {
    console.error('ECharts 渲染失败:', e)
    error.value = true
    errorMessage.value = '图表渲染失败: ' + e.message
  }
}

function formatTime(timestamp) {
  if (!timestamp) return '-'
  const date = new Date(timestamp)
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  })
}

function formatTimeShort(timestamp) {
  if (!timestamp) return ''
  const date = new Date(timestamp)
  return date.toLocaleTimeString('zh-CN', {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  })
}

async function fetchData() {
  loading.value = true
  error.value = false
  errorMessage.value = ''
  
  try {
    const params = {
      sensorType: props.sensorType,
      minutes: selectedMinutes.value
    }
    if (props.machineId) {
      params.machineId = props.machineId
    }
    
    const response = await getTelemetryHistoryGrouped(params)
    historyData.value = response.data || null
    
    await nextTick()
    if (!chartInstance) {
      initChart()
    }
    renderChart()
    
  } catch (e) {
    console.error('获取历史数据失败:', e)
    error.value = true
    errorMessage.value = e.message || '获取数据失败'
  } finally {
    loading.value = false
  }
}

function handleClose() {
  emit('close')
}

watch(() => props.visible, (newVal) => {
  if (newVal) {
    nextTick(() => {
      if (!chartInstance) {
        initChart()
      }
      fetchData()
    })
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (chartInstance) {
    chartInstance.dispose()
    chartInstance = null
  }
})
</script>

<style scoped>
.modal-mask {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0, 0, 0, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  backdrop-filter: blur(4px);
}

.modal-container {
  width: 800px;
  max-width: 90vw;
  max-height: 85vh;
  background: rgba(15, 20, 35, 0.98);
  border: 1px solid rgba(100, 150, 255, 0.25);
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.5);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-bottom: 1px solid rgba(100, 150, 255, 0.15);
}

.modal-header h3 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #e0eeff;
}

.close-btn {
  width: 32px;
  height: 32px;
  border: none;
  background: rgba(100, 150, 255, 0.1);
  border-radius: 6px;
  color: #778899;
  font-size: 16px;
  cursor: pointer;
  transition: all 0.2s;
}

.close-btn:hover {
  background: rgba(255, 68, 68, 0.2);
  color: #ff6666;
}

.modal-body {
  flex: 1;
  min-height: 350px;
  position: relative;
  overflow: hidden;
}

.chart-container {
  width: 100%;
  height: 400px;
}

.loading-state, .error-state, .empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 400px;
  gap: 12px;
}

.loading-spinner {
  width: 40px;
  height: 40px;
  border: 3px solid rgba(100, 150, 255, 0.2);
  border-top-color: #00aaff;
  border-radius: 50%;
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.error-icon, .empty-icon {
  font-size: 48px;
}

.error-text {
  color: #ff6666;
  font-size: 14px;
}

.empty-text {
  color: #aaccff;
  font-size: 16px;
  font-weight: 500;
}

.empty-desc {
  color: #778899;
  font-size: 13px;
  margin: 0;
}

.empty-tip {
  color: #556677;
  font-size: 12px;
  margin: 0;
}

.retry-btn {
  padding: 8px 20px;
  background: rgba(0, 170, 255, 0.2);
  border: 1px solid rgba(0, 170, 255, 0.4);
  border-radius: 6px;
  color: #66ccff;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
}

.retry-btn:hover {
  background: rgba(0, 170, 255, 0.3);
}

.modal-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 20px;
  border-top: 1px solid rgba(100, 150, 255, 0.15);
  background: rgba(10, 14, 26, 0.5);
}

.time-range {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: #778899;
}

.time-select {
  padding: 6px 12px;
  background: rgba(30, 40, 60, 0.8);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 6px;
  color: #aaccff;
  font-size: 13px;
  cursor: pointer;
  outline: none;
}

.time-select:focus {
  border-color: rgba(0, 170, 255, 0.5);
}

.stats-info {
  display: flex;
  gap: 16px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 2px;
}

.stat-label {
  font-size: 11px;
  color: #556677;
}

.stat-value {
  font-size: 13px;
  font-weight: 600;
  color: #aaccff;
  font-family: 'Monaco', 'Consolas', monospace;
}

.stat-min {
  color: #00dd88;
}

.stat-max {
  color: #ff6644;
}

.stat-avg {
  color: #ffaa00;
}
</style>

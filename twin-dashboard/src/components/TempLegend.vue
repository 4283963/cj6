<template>
  <div class="temp-legend">
    <div class="legend-title">温度图例 (°C)</div>
    <div class="legend-bar">
      <div class="gradient-bar"></div>
    </div>
    <div class="legend-labels">
      <span>{{ minTemp }}</span>
      <span>{{ Math.round((minTemp + maxTemp) / 2) }}</span>
      <span>{{ maxTemp }}</span>
    </div>
  </div>
</template>

<script setup>
defineProps({
  minTemp: {
    type: Number,
    default: 20
  },
  maxTemp: {
    type: Number,
    default: 200
  }
})
</script>

<style scoped>
.temp-legend {
  background: rgba(15, 20, 35, 0.85);
  border: 1px solid rgba(100, 150, 255, 0.2);
  border-radius: 8px;
  padding: 12px 16px;
  backdrop-filter: blur(10px);
}

.legend-title {
  font-size: 12px;
  color: #aaccff;
  margin-bottom: 8px;
  text-align: center;
}

.legend-bar {
  height: 12px;
  border-radius: 6px;
  overflow: hidden;
}

.gradient-bar {
  width: 100%;
  height: 100%;
  background: linear-gradient(90deg, 
    #0064ff 0%, 
    #00c8ff 25%, 
    #00ff64 50%, 
    #ff9600 75%, 
    #ff0000 100%
  );
}

.legend-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 6px;
  font-size: 11px;
  color: #778899;
  font-family: 'Monaco', 'Consolas', monospace;
}
</style>

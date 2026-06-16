import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

api.interceptors.response.use(
  response => {
    const data = response.data
    if (data && typeof data === 'object' && 'code' in data && 'data' in data) {
      if (data.code === 200) {
        response.data = data.data
        return response
      } else {
        return Promise.reject(new Error(data.message || '请求失败'))
      }
    }
    return response
  },
  error => {
    console.error('API 请求错误:', error.message)
    return Promise.reject(error)
  }
)

export function getMachineStatus(machineId) {
  if (machineId) {
    return api.get(`/v1/twin/machine/${machineId}/status`)
  }
  return api.get('/v1/twin/machine/status')
}

export function getTelemetryHistory(params) {
  return api.get('/v1/twin/telemetry/history', { params })
}

export function getTelemetryHistoryGrouped(params) {
  return api.get('/v1/twin/telemetry/history/grouped', { params })
}

export function getPlaybackSnapshot(params) {
  return api.get('/v1/twin/playback/snapshot', { params })
}

export function healthCheck() {
  return api.get('/v1/twin/health')
}

export default api

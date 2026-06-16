import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

export function getMachineStatus(machineId) {
  if (machineId) {
    return api.get(`/v1/twin/machine/${machineId}/status`)
  }
  return api.get('/v1/twin/machine/status')
}

export function getTelemetryHistory(params) {
  return api.get('/v1/twin/telemetry/history', { params })
}

export function healthCheck() {
  return api.get('/v1/twin/health')
}

export default api

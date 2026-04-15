import { http } from './http'

export function getHeatmap(params?: Record<string, unknown>) {
  return http.get('/analytics/heatmap', { params })
}

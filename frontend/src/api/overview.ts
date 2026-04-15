import { http } from './http'

export function getOverviewSummary() {
  return http.get('/overview/summary')
}

export function getOverviewTopology() {
  return http.get('/overview/topology')
}

export function getLiveFeed(params?: Record<string, unknown>) {
  return http.get('/overview/live-feed', { params })
}

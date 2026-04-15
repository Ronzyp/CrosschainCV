import { http } from './http'

export function getSystemStatus() {
  return http.get('/system/status')
}

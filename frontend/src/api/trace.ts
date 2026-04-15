import { http } from './http'

export function getTrace(messageId: string) {
  return http.get(`/trace/${encodeURIComponent(messageId)}`)
}

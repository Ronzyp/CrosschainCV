export const REFRESH_INTERVAL_MS = {
  overview: 4000,
  trace: 3000,
  analytics: 10000,
} as const

export type RefreshScene = keyof typeof REFRESH_INTERVAL_MS

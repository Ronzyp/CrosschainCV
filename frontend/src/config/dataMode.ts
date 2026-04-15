export type DataMode = 'mock' | 'live'

const rawMode = (import.meta.env.VITE_DATA_MODE || 'mock').toLowerCase()

export const dataMode: DataMode = rawMode === 'live' ? 'live' : 'mock'

export const isMockMode = dataMode === 'mock'

export const dataModeLabel = isMockMode ? '演示模式' : '真实后端模式'

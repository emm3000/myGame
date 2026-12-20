import type { ScriptedSitting } from './recordSittings'

export const backendSittings: ReadonlyArray<ScriptedSitting> = [
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [],
    exchanges: [{ method: 'GET', path: '/health' }],
  },
]

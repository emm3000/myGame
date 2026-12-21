import type { ScriptedSitting } from '#recordSittings'

export const getHealth: ReadonlyArray<ScriptedSitting> = [
  {
    instant: '2026-12-20T08:00:00Z',
    seeds: [],
    exchanges: [{ method: 'GET', path: '/health', headers: {} }],
  },
]

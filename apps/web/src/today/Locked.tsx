import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { LiveTown } from '../town/liveTown'
import type { BuildStart } from '../town/useBuildStart'
import { NextLevelList } from './NextLevelList'
import { nextLevelRowsOf } from './nextLevelRowsOf'
import { TodaySection } from './TodaySection'

export interface LockedProps {
  readonly town: LiveTown
  readonly buildStart: BuildStart
}

export function Locked({ town, buildStart }: LockedProps): ReactElement | null {
  const copy = usePlayerCopy()
  const rows = nextLevelRowsOf(copy, town).filter(({ state }) => state.kind !== 'affordable')
  if (rows.length === 0) {
    return null
  }
  return (
    <TodaySection title={copy.fixedCopy((catalog) => catalog.todayLocked())}>
      <NextLevelList rows={rows} buildStart={buildStart} />
    </TodaySection>
  )
}

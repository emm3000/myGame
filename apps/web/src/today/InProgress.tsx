import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CountdownLine } from '../design-system/CountdownLine'
import type { LiveTown } from '../town/liveTown'
import { TodaySection } from './TodaySection'
import { workCountdownOf } from './workCountdownOf'

export function InProgress({ town }: { readonly town: LiveTown }): ReactElement | null {
  const copy = usePlayerCopy()
  const countdown = workCountdownOf(copy, town)
  if (countdown === undefined) {
    return null
  }
  return (
    <TodaySection title={copy.fixedCopy((catalog) => catalog.todayInProgress())}>
      <div className="pb-3">
        <div className="flex min-h-secondary items-center pt-3">
          <CountdownLine {...countdown} />
        </div>
      </div>
    </TodaySection>
  )
}

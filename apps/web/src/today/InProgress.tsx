import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CountdownLine } from '../design-system/CountdownLine'
import { NavRow } from '../design-system/NavRow'
import type { LiveTown } from '../town/liveTown'
import { type ProgressRow, progressRowsOf } from './progressRowsOf'
import { TodaySection } from './TodaySection'

function ProgressRowContent({ row }: { readonly row: ProgressRow }): ReactElement {
  const countdown = <CountdownLine {...row.countdown} />
  switch (row.kind) {
    case 'lesson':
      return (
        <NavRow to="/learn/lessons/$lessonId" params={{ lessonId: row.lessonId }}>
          {countdown}
        </NavRow>
      )
    case 'job':
      return <NavRow to="/town/map">{countdown}</NavRow>
    case 'work':
    case 'hiring':
      return <div className="flex min-h-secondary items-center pt-3">{countdown}</div>
  }
}

export function InProgress({ town }: { readonly town: LiveTown }): ReactElement | null {
  const copy = usePlayerCopy()
  const rows = progressRowsOf(copy, town)
  if (rows.length === 0) {
    return null
  }
  return (
    <TodaySection title={copy.fixedCopy((catalog) => catalog.todayInProgress())}>
      <ul className="m-0 flex list-none flex-col p-0">
        {rows.map((row) => (
          <li key={row.kind} className="border-line border-t pb-3 first:border-t-0">
            <ProgressRowContent row={row} />
          </li>
        ))}
      </ul>
    </TodaySection>
  )
}

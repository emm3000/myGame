import { type ReactElement, type ReactNode, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CardAction } from '../design-system/CardAction'
import { FormAlert } from '../design-system/FormAlert'
import { LabelText } from '../design-system/LabelText'
import { refusalLineOf } from '../refusals/refusalLineOf'
import type { BuildStart } from '../town/useBuildStart'
import type { NextLevelRow } from './nextLevelRowsOf'
import { TodayList } from './TodayList'

function NextLevelItem({
  row: { building, title, build, state },
  buildStart,
}: {
  readonly row: NextLevelRow
  readonly buildStart: BuildStart
}): ReactElement {
  const titleId = useId()
  const { chrome, fixedCopy } = usePlayerCopy()
  const refused = buildStart.refused?.subject === building ? buildStart.refused : undefined
  return (
    <li
      aria-labelledby={titleId}
      className="flex flex-col gap-3 border-line border-t py-4 first:border-t-0"
    >
      <h3 id={titleId} className="m-0 font-sans text-ink text-title">
        <LabelText label={title} />
      </h3>
      <CardAction
        type="button"
        tone="goOutlined"
        label={build}
        state={state}
        isWaiting={buildStart.startingBuilding === building}
        workingLine={chrome((catalog) => catalog.shellSending())}
        onAction={() => buildStart.start(building)}
      />
      {refused !== undefined && (
        <FormAlert
          message={fixedCopy((catalog) => refusalLineOf(catalog, refused.refusal, refused.error))}
        />
      )}
    </li>
  )
}

export interface NextLevelListProps {
  readonly rows: ReadonlyArray<NextLevelRow>
  readonly buildStart: BuildStart
  readonly children?: ReactNode
}

export function NextLevelList({ rows, buildStart, children }: NextLevelListProps): ReactElement {
  return (
    <TodayList>
      {rows.map((row) => (
        <NextLevelItem key={row.building} row={row} buildStart={buildStart} />
      ))}
      {children}
    </TodayList>
  )
}

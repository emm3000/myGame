import type { BuildingKind } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CardAction } from '../design-system/CardAction'
import { CostList } from '../design-system/CostList'
import { FormAlert } from '../design-system/FormAlert'
import { LabelText } from '../design-system/LabelText'
import { refusalLineOf } from '../refusals/refusalLineOf'
import type { PlaceAction, PlaceCardContent } from './placeCardOf'
import type { TownWork } from './useTownWork'

export function PlaceNextLevel({
  place,
  card,
  action,
  people,
  work,
}: {
  readonly place: BuildingKind
  readonly card: PlaceCardContent
  readonly action: PlaceAction
  readonly people: number
  readonly work: TownWork
}): ReactElement {
  const copy = usePlayerCopy()
  const refused = work.startRefused?.subject === place ? work.startRefused : undefined
  return (
    <div className="flex flex-col gap-2">
      <div className="flex flex-col gap-3 rounded-md bg-surface-sunken p-5">
        <CostList costs={card.costs} />
        {people > 0 && (
          <p className="m-0 font-sans text-caption text-ink-muted">
            <LabelText label={card.effect} />
          </p>
        )}
        <CardAction
          type="button"
          label={action.label}
          state={action.state}
          isWaiting={work.isStarting}
          workingLine={copy.chrome((catalog) => catalog.shellSending())}
          tone="goOutlined"
          onAction={() => work.start(place)}
        />
      </div>
      {refused !== undefined && (
        <FormAlert
          message={copy.fixedCopy((catalog) =>
            refusalLineOf(catalog, refused.refusal, refused.error),
          )}
        />
      )}
    </div>
  )
}

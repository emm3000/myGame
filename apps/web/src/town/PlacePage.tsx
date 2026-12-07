import type { BuildingKind } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { LabelText } from '../design-system/LabelText'
import { PlaceArt } from '../design-system/PlaceArt'
import { raisedPlaceArtOf } from '../design-system/placeArtOf'
import { useFocusTarget } from '../focus/useFocusTarget'
import type { LiveTown } from './liveTown'
import { PlaceNextLevel } from './PlaceNextLevel'
import { PlaceOwnParts } from './PlaceOwnParts'
import { PlaceWordNeed } from './PlaceWordNeed'
import { PlaceWork } from './PlaceWork'
import { placeCardOf } from './placeCardOf'
import { levelBeforeOf, type Registered } from './registeredBetween'
import type { TownHiring } from './useTownHiring'
import type { TownWork } from './useTownWork'

export interface PlacePageProps {
  readonly place: BuildingKind
  readonly town: LiveTown
  readonly registered: Registered
  readonly work: TownWork
  readonly hiring: TownHiring
}

export function PlacePage({ place, town, registered, work, hiring }: PlacePageProps): ReactElement {
  const copy = usePlayerCopy()
  const title = useFocusTarget<HTMLHeadingElement>()
  const { level, nextLevel } = town.overview.buildings[place]
  const wordsNeeded = nextLevel?.wordsNeeded ?? null
  const card = placeCardOf(copy, place, town)
  return (
    <div className="flex min-w-0 flex-col gap-4">
      <div className="flex justify-center border-ink border-b-control">
        <PlaceArt
          shapes={raisedPlaceArtOf(place, levelBeforeOf(registered.places, place, level), level)}
        />
      </div>
      <div className="flex flex-col gap-1">
        <h1
          ref={title.ref}
          tabIndex={-1}
          className={`m-0 font-sans text-display text-ink ${focusTargetClass}`}
        >
          <LabelText label={card.name} />
        </h1>
        <p className="m-0 font-sans text-ink text-title">
          <LabelText
            label={
              nextLevel === null
                ? copy.chrome((catalog) => catalog.townTopLevel())
                : card.levelLabel
            }
          />
        </p>
      </div>
      {wordsNeeded !== null && <PlaceWordNeed wordsNeeded={wordsNeeded} overview={town.overview} />}
      {nextLevel !== null && card.action !== null && (
        <PlaceNextLevel
          place={place}
          card={card}
          action={card.action}
          people={nextLevel.people}
          work={work}
        />
      )}
      <PlaceWork place={place} town={town} stop={{ work, onStopped: title.focus }} />
      <PlaceOwnParts place={place} town={town} hiring={hiring} />
    </div>
  )
}

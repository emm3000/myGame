import type { BuildingKind, TipKind } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { useFocusTarget } from '../focus/useFocusTarget'
import type { LiveTown } from './liveTown'
import { PlaceTile } from './PlaceTile'
import { levelBeforeOf, type Registered } from './registeredBetween'
import { TipNote } from './TipNote'
import { TownStocks } from './TownStocks'
import type { BuildStart } from './useBuildStart'
import type { TownGuidance } from './useTownGuidance'

export interface TownGridProps {
  readonly town: LiveTown
  readonly registered: Registered
  readonly buildStart: BuildStart
  readonly guidance: Pick<TownGuidance, 'tip' | 'closeTip'>
}

const placesInOrder: ReadonlyArray<BuildingKind> = [
  'homes',
  'farm',
  'school',
  'office',
  'factory',
  'powerStation',
  'storage',
]

const twoCardsAndTheirGapClass =
  'gap-3 grid-cols-[repeat(auto-fill,minmax(min(100%,calc(theme(size.place-card)-theme(spacing.3)/2)),1fr))]'

export function TownGrid({ town, registered, buildStart, guidance }: TownGridProps): ReactElement {
  const { buildings } = town.overview
  const stocksTitle = useFocusTarget<HTMLHeadingElement>()
  const closeTip = (tip: TipKind): void => {
    guidance.closeTip(tip)
    stocksTitle.focus()
  }
  return (
    <div className="flex min-w-0 flex-col gap-4">
      <TownStocks town={town} titleRef={stocksTitle.ref} />
      <TipNote tip={guidance.tip} onClose={closeTip} />
      <ul className={`m-0 grid list-none p-0 ${twoCardsAndTheirGapClass}`}>
        {placesInOrder.map((place) => (
          <PlaceTile
            key={place}
            place={place}
            town={town}
            levelBefore={levelBeforeOf(registered.places, place, buildings[place].level)}
            buildStart={buildStart}
          />
        ))}
      </ul>
    </div>
  )
}

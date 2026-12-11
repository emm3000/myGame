import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { LiveTown } from '../town/liveTown'
import type { BuildStart } from '../town/useBuildStart'
import { NextLevelList } from './NextLevelList'
import { nextLevelRowsOf } from './nextLevelRowsOf'
import { PlacementRow } from './PlacementRow'
import { TodayList } from './TodayList'
import { TodaySection } from './TodaySection'

export interface TownBuilds {
  readonly town: LiveTown
  readonly buildStart: BuildStart
}

export interface CanDoNowProps {
  readonly builds: TownBuilds | undefined
  readonly placementOffer: PlacementOfferState
}

export function CanDoNow({ builds, placementOffer }: CanDoNowProps): ReactElement | null {
  const copy = usePlayerCopy()
  const rows =
    builds === undefined
      ? []
      : nextLevelRowsOf(copy, builds.town).filter(({ state }) => state.kind === 'affordable')
  if (rows.length === 0 && placementOffer === 'hidden') {
    return null
  }
  const placementRow = placementOffer !== 'hidden' && <PlacementRow offer={placementOffer} />
  return (
    <TodaySection title={copy.chrome((catalog) => catalog.todayCanDoNow())}>
      {builds === undefined ? (
        <TodayList>{placementRow}</TodayList>
      ) : (
        <NextLevelList rows={rows} buildStart={builds.buildStart}>
          {placementRow}
        </NextLevelList>
      )}
    </TodaySection>
  )
}

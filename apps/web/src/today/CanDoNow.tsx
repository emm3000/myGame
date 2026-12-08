import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { Label } from '../design-system/Label'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { LiveTown } from '../town/liveTown'
import type { BuildStart } from '../town/useBuildStart'
import { NextLevelList } from './NextLevelList'
import { nextLevelRowsOf } from './nextLevelRowsOf'
import { PlacementRow } from './PlacementRow'
import { TodaySection } from './TodaySection'

export interface CanDoNowProps {
  readonly town: LiveTown
  readonly buildStart: BuildStart
  readonly placementOffer: PlacementOfferState
}

const titleOf = (copy: PlayerCopy, { lessonSlot }: LiveTown): Label =>
  lessonSlot === null
    ? copy.chrome((catalog) => catalog.todayCanDoNow())
    : copy.fixedCopy((catalog) => catalog.todayWhileYouWait())

export function CanDoNow({ town, buildStart, placementOffer }: CanDoNowProps): ReactElement | null {
  const copy = usePlayerCopy()
  const rows = nextLevelRowsOf(copy, town).filter(({ state }) => state.kind === 'affordable')
  if (rows.length === 0 && placementOffer === 'hidden') {
    return null
  }
  return (
    <TodaySection title={titleOf(copy, town)}>
      <NextLevelList rows={rows} buildStart={buildStart}>
        {placementOffer !== 'hidden' && <PlacementRow offer={placementOffer} />}
      </NextLevelList>
    </TodaySection>
  )
}

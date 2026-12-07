import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { Label } from '../design-system/Label'
import { PlacementOffer } from '../placement/PlacementOffer'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import type { LiveTown } from '../town/liveTown'
import { NextLevelList } from './NextLevelList'
import { nextLevelRowsOf } from './nextLevelRowsOf'
import { TodaySection } from './TodaySection'
import type { BuildStart } from './useBuildStart'

export interface NextLevelsProps {
  readonly town: LiveTown
  readonly buildStart: BuildStart
  readonly placementOffer: PlacementOfferState
}

const canDoTitleOf = (copy: PlayerCopy, { lessonSlot }: LiveTown): Label =>
  lessonSlot === null
    ? copy.chrome((catalog) => catalog.todayCanDoNow())
    : copy.fixedCopy((catalog) => catalog.todayWhileYouWait())

export function NextLevels({ town, buildStart, placementOffer }: NextLevelsProps): ReactElement {
  const copy = usePlayerCopy()
  const rows = nextLevelRowsOf(copy, town)
  const canDo = rows.filter(({ state }) => state.kind === 'affordable')
  const locked = rows.filter(({ state }) => state.kind !== 'affordable')
  return (
    <>
      {(canDo.length > 0 || placementOffer !== 'hidden') && (
        <TodaySection title={canDoTitleOf(copy, town)}>
          <NextLevelList rows={canDo} buildStart={buildStart} />
          <PlacementOffer offer={placementOffer} />
        </TodaySection>
      )}
      {locked.length > 0 && (
        <TodaySection title={copy.fixedCopy((catalog) => catalog.todayLocked())}>
          <NextLevelList rows={locked} buildStart={buildStart} />
        </TodaySection>
      )}
    </>
  )
}

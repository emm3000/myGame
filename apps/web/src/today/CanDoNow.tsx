import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { PlacementOfferState } from '../placement/usePlacementOffer'
import { PlacementRow } from './PlacementRow'
import { TodayList } from './TodayList'
import { TodaySection } from './TodaySection'

export interface CanDoNowProps {
  readonly placementOffer: PlacementOfferState
}

export function CanDoNow({ placementOffer }: CanDoNowProps): ReactElement | null {
  const copy = usePlayerCopy()
  if (placementOffer === 'hidden') {
    return null
  }
  return (
    <TodaySection title={copy.chrome((catalog) => catalog.todayCanDoNow())}>
      <TodayList>
        <PlacementRow offer={placementOffer} />
      </TodayList>
    </TodaySection>
  )
}

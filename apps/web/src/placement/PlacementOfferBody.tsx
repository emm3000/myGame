import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import type { PlacementOfferState } from './usePlacementOffer'

export interface PlacementOfferBodyProps {
  readonly offer: Exclude<PlacementOfferState, 'hidden'>
}

export function PlacementOfferBody({ offer }: PlacementOfferBodyProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <>
      <p className="m-0 text-caption text-ink-muted">
        <LabelText label={fixedCopy((catalog) => catalog.placementOfferLine())} />
      </p>
      <ButtonLink tone="door" to="/placement">
        <LabelText
          label={fixedCopy((catalog) =>
            offer === 'offered' ? catalog.placementOfferLink() : catalog.placementOfferResumeLink(),
          )}
        />
      </ButtonLink>
    </>
  )
}

import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { LabelText } from '../design-system/LabelText'
import { PlacementOfferBody, type PlacementOfferBodyProps } from '../placement/PlacementOfferBody'

export function PlacementRow({ offer }: PlacementOfferBodyProps): ReactElement {
  const titleId = useId()
  const { fixedCopy } = usePlayerCopy()
  return (
    <li
      aria-labelledby={titleId}
      className="flex flex-col gap-2 border-line border-t py-4 font-sans first:border-t-0"
    >
      <p id={titleId} className="m-0 text-ink text-title">
        <LabelText label={fixedCopy((catalog) => catalog.placementTitle())} />
      </p>
      <PlacementOfferBody offer={offer} />
    </li>
  )
}

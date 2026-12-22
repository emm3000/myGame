import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'

export function PlacementOffer({ isStarted }: { readonly isStarted: boolean }): ReactElement {
  const titleId = useId()
  const { fixedCopy } = usePlayerCopy()
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-2 font-sans">
      <h2 id={titleId} className="m-0 text-heading text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.placementTitle())} />
      </h2>
      <p className="m-0 text-caption text-ink-muted">
        <LabelText label={fixedCopy((catalog) => catalog.placementOfferLine())} />
      </p>
      <ButtonLink tone="door" href="/placement">
        <LabelText
          label={fixedCopy((catalog) =>
            isStarted ? catalog.placementOfferResumeLink() : catalog.placementOfferLink(),
          )}
        />
      </ButtonLink>
    </section>
  )
}

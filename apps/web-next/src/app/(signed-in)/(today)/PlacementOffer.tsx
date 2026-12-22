import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import { TodaySection } from './TodaySection'

export function PlacementOffer({ isStarted }: { readonly isStarted: boolean }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  return (
    <TodaySection title={chrome((catalog) => catalog.todayCanDoNow())}>
      <div className="flex flex-col gap-2 py-4">
        <p className="m-0 text-ink text-title">
          <LabelText label={fixedCopy((catalog) => catalog.placementTitle())} />
        </p>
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
      </div>
    </TodaySection>
  )
}

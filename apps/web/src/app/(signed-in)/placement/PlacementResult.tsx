import type { ReactElement, RefCallback } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { focusTargetClass } from '@/design-system/focusTargetClass'
import { LabelText } from '@/design-system/LabelText'
import { BandScores, type BandScoresProps } from './BandScores'

export interface PlacementResultProps extends BandScoresProps {
  readonly titleRef: RefCallback<HTMLElement>
}

export function PlacementResult({ scores, titleRef }: PlacementResultProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  if (scores.length === 0) {
    return (
      <p
        ref={titleRef}
        tabIndex={-1}
        className={`m-0 font-sans text-body text-ink ${focusTargetClass}`}
      >
        <LabelText label={fixedCopy((catalog) => catalog.placementClosedNone())} />
      </p>
    )
  }
  return (
    <div className="flex flex-col gap-4">
      <h2
        ref={titleRef}
        tabIndex={-1}
        className={`m-0 font-sans text-heading text-ink ${focusTargetClass}`}
      >
        <LabelText label={fixedCopy((catalog) => catalog.placementResultTitle())} />
      </h2>
      <BandScores scores={scores} />
    </div>
  )
}

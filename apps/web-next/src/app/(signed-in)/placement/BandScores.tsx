import type { Placement } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { LabelText } from '@/design-system/LabelText'

export interface BandScoresProps {
  readonly scores: Extract<Placement, { readonly kind: 'closed' }>['scores']
}

export function BandScores({ scores }: BandScoresProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0">
      {scores.map(({ band, score, isPlacedOut }) => (
        <li key={band} className="flex flex-col border-line border-t pt-2 font-sans">
          <span className="text-body text-ink">
            <LabelText
              label={fixedCopy((catalog) => catalog.placementResultBand({ band, score }))}
            />
          </span>
          <span className="text-caption text-ink-muted">
            <LabelText
              label={fixedCopy((catalog) =>
                isPlacedOut ? catalog.placementPlacedOut() : catalog.placementNotPlacedOut(),
              )}
            />
          </span>
        </li>
      ))}
    </ul>
  )
}

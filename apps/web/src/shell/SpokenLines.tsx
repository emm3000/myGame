import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { LiveRegion } from '../design-system/LiveRegion'
import type { RetainedRise } from '../learner/retainedRiseBetween'
import type { LearnerState } from '../learner/useLearner'

export interface SpokenLinesProps {
  readonly copy: PlayerCopy
  readonly learner: Extract<LearnerState, { readonly kind: 'read' }> | undefined
}

const retainedRiseLabelsOf = (
  copy: PlayerCopy,
  rise: RetainedRise | undefined,
): ReadonlyArray<Label> =>
  rise === undefined
    ? []
    : [
        copy.chrome((catalog) =>
          catalog.shellRetainedWords({ count: rise.count, total: rise.total }),
        ),
      ]

export function SpokenLines({ copy, learner }: SpokenLinesProps): ReactElement {
  return (
    <LiveRegion
      labels={retainedRiseLabelsOf(copy, learner?.retainedRise)}
      sequence={learner?.readSequence ?? 0}
    />
  )
}

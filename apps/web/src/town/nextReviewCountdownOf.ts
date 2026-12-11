import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import { finishTimeOf } from './finishTimeOf'

export const nextReviewCountdownOf = (
  copy: PlayerCopy,
  nextDueSeconds: number | null,
  at: Date,
): SlotCountdown | undefined =>
  nextDueSeconds === null
    ? undefined
    : {
        words: copy.chrome((catalog) => catalog.reviewNextReview()),
        time: finishTimeOf(copy, nextDueSeconds, at),
      }

import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import { finishTimeOf } from './finishTimeOf'
import type { LiveTown } from './liveTown'

export const nextReviewCountdownOf = (
  copy: PlayerCopy,
  { nextDueSeconds, at }: LiveTown,
): SlotCountdown | undefined =>
  nextDueSeconds === null
    ? undefined
    : {
        words: copy.chrome((catalog) => catalog.reviewNextReview()),
        time: finishTimeOf(copy, nextDueSeconds, at),
      }

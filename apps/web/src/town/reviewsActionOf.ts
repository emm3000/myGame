import type { PlayerCopy } from '../copy/PlayerCopy'
import type { NextStepAction } from './NextStepAction'
import { readWordsActionOf } from './readWordsActionOf'

export const reviewsActionOf = (
  copy: PlayerCopy,
  [firstUnread]: ReadonlyArray<string>,
): NextStepAction =>
  firstUnread === undefined
    ? { label: copy.chrome((catalog) => catalog.reportStartReviews()), to: '/reviews' }
    : readWordsActionOf(copy, firstUnread)

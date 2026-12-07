import type { NextStep } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import type { Label } from '../design-system/Label'
import { finishTimeOf } from './finishTimeOf'
import { type LessonName, lessonNameOf } from './lessonNameOf'
import type { LiveTown } from './liveTown'

export type Step<Kind extends NextStep['kind']> = Extract<NextStep, { readonly kind: Kind }>

export type NextStepAction =
  | { readonly label: Label; readonly to: '/reviews' }
  | { readonly label: Label; readonly to: '/learn/lessons/$lessonId'; readonly lessonId: string }

const readyWordsOf = (copy: PlayerCopy, name: LessonName): Label => {
  switch (name.kind) {
    case 'shelved':
      return copy.chrome((catalog) => catalog.townNextLessonReadyIn({ number: name.number }))
    case 'released':
      return copy.fixedCopy((catalog) =>
        catalog.townNextReleasedReadyIn({ band: name.band, number: name.set }),
      )
    default: {
      const unreachable: never = name
      return unreachable
    }
  }
}

export const lessonCountdownOf = (
  copy: PlayerCopy,
  { lessonSlot, overview, at }: LiveTown,
): SlotCountdown | undefined =>
  lessonSlot === null
    ? undefined
    : {
        words: readyWordsOf(copy, lessonNameOf(lessonSlot.lessonId, overview)),
        time: finishTimeOf(copy, lessonSlot.remainingSeconds, at),
      }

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

export const readWordsActionOf = (copy: PlayerCopy, lessonId: string): NextStepAction => ({
  label: copy.chrome((catalog) => catalog.schoolLessonReadWords()),
  to: '/learn/lessons/$lessonId',
  lessonId,
})

export const reviewsActionOf = (
  copy: PlayerCopy,
  [firstUnread]: ReadonlyArray<string>,
): NextStepAction =>
  firstUnread === undefined
    ? { label: copy.chrome((catalog) => catalog.reportStartReviews()), to: '/reviews' }
    : readWordsActionOf(copy, firstUnread)

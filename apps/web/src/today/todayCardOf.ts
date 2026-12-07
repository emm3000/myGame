import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import { formatQuantity } from '../design-system/formatQuantity'
import type { Label } from '../design-system/Label'
import { lessonNumberOf } from '../town/lessonNameOf'
import type { LiveTown } from '../town/liveTown'
import {
  lessonCountdownOf,
  type NextStepAction,
  nextReviewCountdownOf,
  readWordsActionOf,
  reviewsActionOf,
  type Step,
} from '../town/nextStepCardOf'

export type TodayCard =
  | { readonly kind: 'study'; readonly line: Label; readonly lessonId: string; readonly go: Label }
  | { readonly kind: 'reviews'; readonly line: Label; readonly action: NextStepAction }
  | { readonly kind: 'check'; readonly line: Label; readonly step: Step<'holdoutCheck'> }
  | {
      readonly kind: 'lessonRunning'
      readonly countdown: SlotCountdown
      readonly action: NextStepAction
    }
  | {
      readonly kind: 'caughtUp'
      readonly line: Label
      readonly nextReview: SlotCountdown | undefined
    }

function lessonToStudyCardOf(copy: PlayerCopy, lessonId: string, town: LiveTown): TodayCard {
  const number = lessonNumberOf(lessonId, town.overview)
  return {
    kind: 'study',
    line: copy.chrome((catalog) => catalog.schoolLessonTitle({ number })),
    lessonId,
    go: copy.chrome((catalog) => catalog.schoolLessonStudy({ number })),
  }
}

const releasedLessonCardOf = (
  copy: PlayerCopy,
  { lessonId, band, position }: Step<'releasedLesson'>,
): TodayCard => ({
  kind: 'study',
  line: copy.fixedCopy((catalog) => catalog.townNextReleasedLesson({ band, number: position })),
  lessonId,
  go: copy.fixedCopy((catalog) => catalog.schoolReleasedStudy()),
})

function lessonRunningCardOf(copy: PlayerCopy, town: LiveTown): TodayCard | undefined {
  const countdown = lessonCountdownOf(copy, town)
  return town.lessonSlot === null || countdown === undefined
    ? undefined
    : {
        kind: 'lessonRunning',
        countdown,
        action: readWordsActionOf(copy, town.lessonSlot.lessonId),
      }
}

const caughtUpLineOf = (
  copy: PlayerCopy,
  reason: Step<'caughtUp'>['reason'],
  { inLearning, cap }: LiveTown['overview']['learning'],
): Label =>
  copy.chrome((catalog) =>
    reason === 'learningCap'
      ? catalog.schoolLearning({ inLearning, cap })
      : catalog.reportNoReviewsDue(),
  )

export function todayCardOf(copy: PlayerCopy, town: LiveTown): TodayCard | undefined {
  const { nextStep: step } = town.overview
  switch (step.kind) {
    case 'lessonToStudy':
      return lessonToStudyCardOf(copy, step.lessonId, town)
    case 'releasedLesson':
      return releasedLessonCardOf(copy, step)
    case 'reviews':
      return {
        kind: 'reviews',
        line: copy.chrome((catalog) =>
          catalog.reportReviewsDue({ count: formatQuantity(step.count) }),
        ),
        action: reviewsActionOf(copy, step.readFirst),
      }
    case 'holdoutCheck':
      return {
        kind: 'check',
        line: copy.fixedCopy((catalog) => catalog.townNextHoldoutCheck({ band: step.band })),
        step,
      }
    case 'lessonRunning':
      return lessonRunningCardOf(copy, town)
    case 'caughtUp':
      return {
        kind: 'caughtUp',
        line: caughtUpLineOf(copy, step.reason, town.overview.learning),
        nextReview: nextReviewCountdownOf(copy, town),
      }
    default: {
      const unreachable: never = step
      return unreachable
    }
  }
}

import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import { formatQuantity } from '../design-system/formatQuantity'
import type { Label } from '../design-system/Label'
import { lessonNumberOf } from '../learner/lessonNumberOf'
import type { NextStepAction } from '../learner/NextStepAction'
import { nextReviewCountdownOf } from '../learner/nextReviewCountdownOf'
import { reviewsActionOf } from '../learner/reviewsActionOf'
import type { LiveLearner } from '../learner/useLearner'

export type TodayCard =
  | { readonly kind: 'study'; readonly line: Label; readonly lessonId: string; readonly go: Label }
  | { readonly kind: 'reviews'; readonly line: Label; readonly action: NextStepAction }
  | {
      readonly kind: 'caughtUp'
      readonly line: Label
      readonly nextReview: SlotCountdown | undefined
    }

function lessonToStudyCardOf(copy: PlayerCopy, lessonId: string, learner: LiveLearner): TodayCard {
  const number = lessonNumberOf(lessonId, learner.overview)
  return {
    kind: 'study',
    line: copy.chrome((catalog) => catalog.schoolLessonTitle({ number })),
    lessonId,
    go: copy.chrome((catalog) => catalog.schoolLessonStudy({ number })),
  }
}

export function todayCardOf(copy: PlayerCopy, learner: LiveLearner): TodayCard {
  const { nextStep: step } = learner.overview
  switch (step.kind) {
    case 'lessonToStudy':
      return lessonToStudyCardOf(copy, step.lessonId, learner)
    case 'reviews':
      return {
        kind: 'reviews',
        line: copy.chrome((catalog) =>
          catalog.reportReviewsDue({ count: formatQuantity(step.count) }),
        ),
        action: reviewsActionOf(copy, step.readFirst),
      }
    case 'caughtUp':
      return {
        kind: 'caughtUp',
        line: copy.chrome((catalog) => catalog.reportNoReviewsDue()),
        nextReview: nextReviewCountdownOf(copy, learner.nextDueSeconds, learner.at),
      }
  }
}

import type { LearnerNextStep } from '@mygame/contracts'
import { type ReactElement, type ReactNode, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CountdownLine } from '../design-system/CountdownLine'
import { formatQuantity } from '../design-system/formatQuantity'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { NextStepLink } from '../learner/NextStepLink'
import { nextReviewCountdownOf } from '../learner/nextReviewCountdownOf'
import { reviewsActionOf } from '../learner/reviewsActionOf'
import type { LiveLearner } from '../learner/useLearner'
import { readWordsLabelOf } from './readWordsLabelOf'

function ReviewsCard({
  line,
  children,
}: {
  readonly line: Label
  readonly children: ReactNode
}): ReactElement {
  const lineId = useId()
  return (
    <section
      aria-labelledby={lineId}
      className="flex flex-col gap-3 rounded-md bg-surface-raised p-5"
    >
      <h2 id={lineId} className="m-0 font-sans text-heading text-ink">
        <LabelText label={line} />
      </h2>
      {children}
    </section>
  )
}

function ReviewsDue({
  step,
  learner,
}: {
  readonly step: Extract<LearnerNextStep, { readonly kind: 'reviews' }>
  readonly learner: LiveLearner
}): ReactElement {
  const copy = usePlayerCopy()
  const action = reviewsActionOf(copy, step.readFirst)
  return (
    <ReviewsCard
      line={copy.chrome((catalog) =>
        catalog.reportReviewsDue({ count: formatQuantity(step.count) }),
      )}
    >
      <NextStepLink
        action={
          action.to === '/learn/lessons/$lessonId'
            ? { ...action, label: readWordsLabelOf(action.lessonId, learner.overview, copy) }
            : action
        }
        tone="goOutlined"
      />
    </ReviewsCard>
  )
}

export function ReviewsRow({ learner }: { readonly learner: LiveLearner }): ReactElement {
  const copy = usePlayerCopy()
  const { nextStep } = learner.overview
  if (nextStep.kind === 'reviews') {
    return <ReviewsDue step={nextStep} learner={learner} />
  }
  const nextReview =
    learner.nextDueSeconds === 0
      ? undefined
      : nextReviewCountdownOf(copy, learner.nextDueSeconds, learner.at)
  return (
    <ReviewsCard line={copy.chrome((catalog) => catalog.reportNoReviewsDue())}>
      {nextReview !== undefined && <CountdownLine {...nextReview} />}
    </ReviewsCard>
  )
}

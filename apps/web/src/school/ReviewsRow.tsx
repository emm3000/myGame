import { type ReactElement, type ReactNode, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CountdownLine } from '../design-system/CountdownLine'
import { formatQuantity } from '../design-system/formatQuantity'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import type { LiveTown } from '../town/liveTown'
import { NextStepLink } from '../town/NextStepLink'
import { nextReviewCountdownOf } from '../town/nextReviewCountdownOf'
import { reviewsActionOf } from '../town/reviewsActionOf'
import type { Step } from '../town/Step'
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
  town,
}: {
  readonly step: Step<'reviews'>
  readonly town: LiveTown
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
            ? { ...action, label: readWordsLabelOf(action.lessonId, town.overview, copy) }
            : action
        }
        tone="goOutlined"
      />
    </ReviewsCard>
  )
}

export function ReviewsRow({ town }: { readonly town: LiveTown }): ReactElement | null {
  const copy = usePlayerCopy()
  const { nextStep } = town.overview
  if (nextStep.kind === 'reviews') {
    return <ReviewsDue step={nextStep} town={town} />
  }
  const isReviewDue = town.nextDueSeconds === 0
  if (nextStep.kind === 'holdoutCheck' && isReviewDue) {
    return null
  }
  const nextReview = isReviewDue
    ? undefined
    : nextReviewCountdownOf(copy, town.nextDueSeconds, town.at)
  return (
    <ReviewsCard line={copy.chrome((catalog) => catalog.reportNoReviewsDue())}>
      {nextReview !== undefined && <CountdownLine {...nextReview} />}
    </ReviewsCard>
  )
}

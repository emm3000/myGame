import type { LearnerOverview } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { formatQuantity } from '@/design-system/formatQuantity'
import { LabelText } from '@/design-system/LabelText'
import { NextReviewLine } from '@/learner/NextReviewLine'
import { ReviewsLink } from './ReviewsLink'

export function ReviewsCard({ learner }: { readonly learner: LearnerOverview }): ReactElement {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  const { lessons, nextStep, nextDueAt } = learner
  const title = chrome((catalog) =>
    nextStep.kind === 'reviews'
      ? catalog.reviewDue({ count: formatQuantity(nextStep.count) })
      : catalog.reviewNoneDue(),
  )
  return (
    <section
      aria-labelledby={titleId}
      className="flex flex-col gap-3 rounded-md bg-surface-raised p-5"
    >
      <h2 id={titleId} className="m-0 font-sans text-heading text-ink">
        <LabelText label={title} />
      </h2>
      {nextStep.kind === 'reviews' && (
        <ReviewsLink unreadLessonId={nextStep.readFirst[0]} lessons={lessons} />
      )}
      {nextStep.kind !== 'reviews' && nextDueAt !== null && (
        <NextReviewLine nextDueAt={nextDueAt} ground="paper" />
      )}
    </section>
  )
}

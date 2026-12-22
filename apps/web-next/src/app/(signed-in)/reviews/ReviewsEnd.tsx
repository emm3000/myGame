import type { Reviews } from '@mygame/contracts'
import type { ReactElement } from 'react'
import type { PlayerCopy } from '@/copy/PlayerCopy'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import type { Lesson } from '@/learner/Lesson'
import { NextReviewLine } from '@/learner/NextReviewLine'
import { LessonUnderWay } from './LessonUnderWay'

export interface ReviewsEndProps {
  readonly lessons: ReadonlyArray<Lesson>
  readonly reviews: Reviews
}

function lineOf({ due, nextDueAt }: Reviews, { chrome, fixedCopy }: PlayerCopy): Label {
  if (due.length > 0) {
    return fixedCopy((catalog) => catalog.reviewSentencesOnPhone())
  }
  if (nextDueAt === null) {
    return chrome((catalog) => catalog.reviewNoCards())
  }
  return chrome((catalog) => catalog.reviewNothingDue())
}

export function ReviewsEnd({ lessons, reviews }: ReviewsEndProps): ReactElement {
  const copy = usePlayerCopy()
  const nextDueAt = reviews.due.length > 0 ? null : reviews.nextDueAt
  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-3 rounded-md bg-surface-raised p-5">
        <p className="m-0 font-sans text-body text-ink">
          <LabelText label={lineOf(reviews, copy)} />
        </p>
        {nextDueAt !== null && <NextReviewLine nextDueAt={nextDueAt} ground="paper" />}
      </div>
      {nextDueAt !== null && <LessonUnderWay lessons={lessons} />}
      <ButtonLink tone="go" href="/">
        <LabelText label={copy.chrome((catalog) => catalog.reviewBackToToday())} />
      </ButtonLink>
    </div>
  )
}

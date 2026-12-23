'use client'
import type { Reviews } from '@mygame/contracts'
import { useRouter } from 'next/navigation'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { useStepFocus } from '@/design-system/useStepFocus'
import type { Lesson } from '@/learner/Lesson'
import { LessonReady } from './LessonReady'
import { ReviewCard } from './ReviewCard'
import { ReviewsEnd } from './ReviewsEnd'
import { ReviewsFailed } from './ReviewsFailed'
import { ReviewsTitled } from './ReviewsTitled'
import { useReviewWalk } from './useReviewWalk'

export interface ReviewsScreenProps {
  readonly lessons: ReadonlyArray<Lesson>
  readonly reviews: Reviews | 'failed'
}

export function ReviewsScreen({ lessons, reviews }: ReviewsScreenProps): ReactElement {
  const router = useRouter()
  const { isTrying, tryAgain } = useTryAgain(() => router.refresh())
  const walk = useReviewWalk(reviews)
  const title = useStepFocus(`card ${walk.cardsBefore}`)
  const { card } = walk

  if (card?.isLessonReady) {
    return (
      <ReviewsTitled titleRef={title.ref}>
        <LessonReady lessonId={card.review.lessonId} lessons={lessons} />
      </ReviewsTitled>
    )
  }
  if (card !== undefined) {
    return (
      <ReviewsTitled titleRef={title.ref}>
        <ReviewCard card={card} walk={walk} lessons={lessons} />
      </ReviewsTitled>
    )
  }
  if (reviews === 'failed') {
    return (
      <ReviewsTitled titleRef={title.ref}>
        <ReviewsFailed isTrying={isTrying} tryAgain={tryAgain} />
      </ReviewsTitled>
    )
  }
  return (
    <ReviewsTitled titleRef={title.ref}>
      <ReviewsEnd lessons={lessons} reviews={reviews} />
    </ReviewsTitled>
  )
}

'use client'
import type { Reviews } from '@mygame/contracts'
import { useRouter } from 'next/navigation'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import type { Lesson } from '@/learner/Lesson'
import { ReviewsEnd } from './ReviewsEnd'
import { ReviewsFailed } from './ReviewsFailed'
import { ReviewsTitled } from './ReviewsTitled'

export interface ReviewsScreenProps {
  readonly lessons: ReadonlyArray<Lesson>
  readonly reviews: Reviews | 'failed'
}

export function ReviewsScreen({ lessons, reviews }: ReviewsScreenProps): ReactElement {
  const router = useRouter()
  const { isTrying, tryAgain } = useTryAgain(() => router.refresh())

  if (reviews === 'failed') {
    return (
      <ReviewsTitled>
        <ReviewsFailed isTrying={isTrying} tryAgain={tryAgain} />
      </ReviewsTitled>
    )
  }
  const canAnswerHere = reviews.due.some(({ mode }) => mode !== 'sentence')
  return (
    <ReviewsTitled>
      {!canAnswerHere && <ReviewsEnd lessons={lessons} reviews={reviews} />}
    </ReviewsTitled>
  )
}

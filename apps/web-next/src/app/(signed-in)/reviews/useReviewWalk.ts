import type { DueReview, Reviews } from '@mygame/contracts'
import { useRouter } from 'next/navigation'
import { useState, useTransition } from 'react'
import type { CardOnScreen, ReviewHere } from './CardOnScreen'
import { useCardKeptUntilLeft } from './useCardKeptUntilLeft'
import { useLessonsStartedMeanwhile } from './useLessonsStartedMeanwhile'

export interface ReviewWalk {
  readonly card: CardOnScreen | undefined
  readonly cardsBefore: number
  readonly isDealt: boolean
  readonly hasNext: boolean
  readonly isLeaving: boolean
  readonly goToNext: (wasRight: boolean) => void
  readonly leaveOnceReadAgain: () => void
}

const canAnswerHere = (review: DueReview): review is ReviewHere => review.mode !== 'sentence'

const isSameReview = (one: DueReview, other: DueReview | undefined): boolean =>
  one.wordId === other?.wordId && one.dueAt === other.dueAt

export function useReviewWalk(reviews: Reviews | 'failed'): ReviewWalk {
  const router = useRouter()
  const startedMeanwhile = useLessonsStartedMeanwhile(reviews)
  const [answered, setAnswered] = useState<ReadonlyArray<DueReview>>([])
  const [isDealt, setIsDealt] = useState(false)
  const [isLeaving, startLeaving] = useTransition()

  const due = reviews === 'failed' ? [] : reviews.due
  const stillDue = due.filter((review) => !answered.some((past) => isSameReview(past, review)))
  const dueHere = stillDue.filter(canAnswerHere)
  const firstHere = dueHere[0]
  const firstDue = firstHere && {
    review: firstHere,
    dueCount: stillDue.length,
    isLessonReady: startedMeanwhile.includes(firstHere.lessonId),
  }
  const { card, cardsBefore, leaveCard } = useCardKeptUntilLeft(firstDue)
  const hasNext = dueHere.some((review) => !isSameReview(review, card?.review))

  const goToNext = (wasRight: boolean): void => {
    setAnswered(card === undefined ? answered : [...answered, card.review])
    setIsDealt(wasRight)
    leaveCard()
  }

  const leaveOnceReadAgain = (): void =>
    startLeaving(() => {
      router.refresh()
      setIsDealt(false)
      leaveCard()
    })

  return { card, cardsBefore, isDealt, hasNext, isLeaving, goToNext, leaveOnceReadAgain }
}

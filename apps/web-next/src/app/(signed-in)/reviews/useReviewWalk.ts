import type { DueReview, Reviews } from '@mygame/contracts'
import { useRouter } from 'next/navigation'
import { useState, useTransition } from 'react'

export type ReviewHere = Exclude<DueReview, { readonly mode: 'sentence' }>

export interface CardOnScreen {
  readonly review: ReviewHere
  readonly dueCount: number
  readonly isLessonReady: boolean
}

export interface ReviewWalk {
  readonly card: CardOnScreen | undefined
  readonly cardsBefore: number
  readonly isDealt: boolean
  readonly hasNext: boolean
  readonly isLettingGo: boolean
  readonly goToNext: (wasRight: boolean) => void
  readonly letGo: () => void
}

const canAnswerHere = (review: DueReview): review is ReviewHere => review.mode !== 'sentence'

const isSameReview = (one: DueReview, other: DueReview | undefined): boolean =>
  one.wordId === other?.wordId && one.dueAt === other.dueAt

export function useReviewWalk(reviews: Reviews | 'failed'): ReviewWalk {
  const router = useRouter()
  const [readFirstOnOpening, setReadFirstOnOpening] = useState<ReadonlyArray<string>>()
  const [card, setCard] = useState<CardOnScreen>()
  const [answered, setAnswered] = useState<ReadonlyArray<DueReview>>([])
  const [cardsBefore, setCardsBefore] = useState(0)
  const [isDealt, setIsDealt] = useState(false)
  const [isLettingGo, startLettingGo] = useTransition()

  if (readFirstOnOpening === undefined && reviews !== 'failed') {
    setReadFirstOnOpening(reviews.readFirst)
  }

  const due = reviews === 'failed' ? [] : reviews.due
  const readFirst: ReadonlyArray<string> = reviews === 'failed' ? [] : reviews.readFirst
  const stillDue = due.filter((review) => !answered.some((past) => isSameReview(past, review)))
  const next = stillDue.filter(canAnswerHere).find((review) => !isSameReview(review, card?.review))

  if (card === undefined && next !== undefined) {
    const wasReadBefore = readFirstOnOpening?.includes(next.lessonId) ?? true
    setCard({
      review: next,
      dueCount: stillDue.length,
      isLessonReady: readFirst.includes(next.lessonId) && !wasReadBefore,
    })
  }

  const leaveCard = (): void => {
    setCard(undefined)
    setCardsBefore((count) => count + 1)
  }

  const goToNext = (wasRight: boolean): void => {
    setAnswered(card === undefined ? answered : [...answered, card.review])
    setIsDealt(wasRight)
    leaveCard()
  }

  const letGo = (): void =>
    startLettingGo(() => {
      router.refresh()
      setIsDealt(false)
      leaveCard()
    })

  const hasNext = next !== undefined
  return { card, cardsBefore, isDealt, hasNext, isLettingGo, goToNext, letGo }
}

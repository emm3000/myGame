import type { LearnerOverview, Reviews } from '@mygame/contracts'
import { createFileRoute } from '@tanstack/react-router'
import type { ReactElement } from 'react'
import type { PlayerCopy } from '../../copy/PlayerCopy'
import { usePlayerCopy } from '../../copy/usePlayerCopy'
import type { Label } from '../../design-system/Label'
import { useLayoutLearner } from '../../learner/useLayoutLearner'
import type { LessonNumberOf } from '../../review/LessonNumberOf'
import type { ReviewEndPath } from '../../review/ReviewEnd'
import { ReviewScreen, type ReviewScreenState } from '../../review/ReviewScreen'
import { type ReviewHandle, useReview } from '../../review/useReview'
import { useReviews } from '../../review/useReviews'
import { formatFinish } from '../../time/formatFinish'
import { secondsBetween } from '../../time/secondsBetween'
import { lessonNumberOf } from '../../town/lessonNumberOf'
import { useLayoutTown } from '../../town/useLayoutTown'

interface ReviewRead {
  readonly reviews: Reviews
  readonly arrivalReadFirst: ReadonlyArray<string>
  readonly at: Date
  readonly learner: LearnerOverview | undefined
}

function nextReviewOf(copy: PlayerCopy, nextDueAt: string, at: Date): Label {
  const remainingSeconds = Math.max(0, secondsBetween(at.toISOString(), nextDueAt))
  return copy.chrome((catalog) => formatFinish(catalog, remainingSeconds, at))
}

function pathOf(learner: LearnerOverview | undefined): ReviewEndPath | undefined {
  if (learner === undefined) {
    return undefined
  }
  const lesson = learner.lessons.find(
    ({ isRetained, words }) =>
      !isRetained && words.some(({ standing }) => standing !== 'notStarted'),
  )
  if (lesson === undefined) {
    return undefined
  }
  return {
    lessonNumber: lessonNumberOf(lesson.id, learner),
    standings: lesson.words.map(({ standing }) => standing),
  }
}

const lessonNumberLookupOf =
  (learner: LearnerOverview | undefined): LessonNumberOf =>
  (lessonId) =>
    learner?.lessons.some(({ id }) => id === lessonId) === true
      ? lessonNumberOf(lessonId, learner)
      : undefined

function finishedLessonOf(
  card: ReviewHandle['card'],
  { reviews, arrivalReadFirst }: ReviewRead,
): string | undefined {
  if (card === undefined || arrivalReadFirst.includes(card.lessonId)) {
    return undefined
  }
  return reviews.readFirst.includes(card.lessonId) ? card.lessonId : undefined
}

function readStateOf(copy: PlayerCopy, read: ReviewRead, review: ReviewHandle): ReviewScreenState {
  const finishedLessonId = finishedLessonOf(review.card, read)
  if (finishedLessonId !== undefined) {
    return {
      kind: 'lessonReady',
      lessonId: finishedLessonId,
      lessonNumber:
        read.learner === undefined ? undefined : lessonNumberOf(finishedLessonId, read.learner),
    }
  }
  if (review.card !== undefined) {
    return {
      kind: 'card',
      card: review.card,
      dueCount: review.dueCount,
      review,
      lessonNumberOf: lessonNumberLookupOf(read.learner),
    }
  }
  if (read.reviews.due.length > 0) {
    return { kind: 'sentencesOnPhone' }
  }
  if (read.reviews.nextDueAt === null) {
    return { kind: 'noCards' }
  }
  return {
    kind: 'nothingDue',
    nextReview: nextReviewOf(copy, read.reviews.nextDueAt, read.at),
    path: pathOf(read.learner),
  }
}

function ReviewPage(): ReactElement {
  const { apiClient } = Route.useRouteContext()
  const { state, reread } = useReviews(apiClient)
  const reviews = state.kind === 'read' ? state.reviews : undefined
  const town = useLayoutTown()
  const copy = usePlayerCopy()
  const learnerRead = useLayoutLearner()
  const learner = learnerRead.state.kind === 'read' ? learnerRead.state.learner.overview : undefined
  const rereadAfterAnswer = async (): Promise<void> => {
    town.reread()
    learnerRead.reread()
    await reread()
  }
  const review = useReview(apiClient, reviews?.due ?? [], rereadAfterAnswer)
  switch (state.kind) {
    case 'loading':
      return <ReviewScreen state={{ kind: 'loading' }} />
    case 'refused':
      return <ReviewScreen state={{ kind: 'failed', onRetry: () => void reread() }} />
    case 'read':
      return <ReviewScreen state={readStateOf(copy, { ...state, learner }, review)} />
    default: {
      const unreachable: never = state
      return unreachable
    }
  }
}

export const Route = createFileRoute('/_signedIn/reviews')({
  component: ReviewPage,
})

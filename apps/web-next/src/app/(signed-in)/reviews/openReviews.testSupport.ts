import type { DueReview } from '@mygame/contracts'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner } from '@/testing/startFakeApi.testSupport'
import ReviewsPage from './page'

export const openReviews = (): Promise<void> => openSignedIn('/reviews', ReviewsPage)

export const secondsAfterRead = (seconds: number): string =>
  new Date(Date.parse(knownLearner.readAt) + seconds * 1000).toISOString()

const schoolDue = {
  wordId: 'word-school',
  lessonId: 'lesson-1',
  dueAt: secondsAfterRead(-60),
  gloss: 'escuela',
  gappedFrame: [{ text: "We're at ____.", support: null }],
}

export const recallDue: DueReview = { ...schoolDue, mode: 'recall' }

export const sentenceDue: DueReview = { ...schoolDue, mode: 'sentence', comparison: null }

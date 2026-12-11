import { assert } from 'vitest'
import type { BandStart } from '#holdout/domain/BandStart'
import { inMemoryBandStarts } from '#holdout/testing/inMemoryBandStarts'
import { dueInstantOf } from '#memory/domain/dueInstantOf'
import { MemoryCard } from '#memory/domain/MemoryCard'
import type { MemoryRating } from '#memory/domain/MemoryRating'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { reviewMemoryCard } from '#memory/domain/reviewMemoryCard'
import type { Clock } from '#platform/domain/Clock'
import { Instant } from '#time/Instant'
import { inMemoryBands } from '../../curriculum/testing/inMemoryBands'
import { inMemoryLessons } from '../../curriculum/testing/inMemoryLessons'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import type { HeldCard } from '../../domain/HeldCard'
import { heldCardsOf } from '../../domain/HeldCards'
import type { Lesson } from '../../domain/Lesson'
import type { RetainedLesson } from '../../retention/domain/RetainedLesson'
import type { RetainedLessonRepository } from '../../retention/domain/RetainedLessonRepository'
import { inMemoryRetainedLessons } from '../../retention/testing/inMemoryRetainedLessons'
import { type InMemoryCards, inMemoryCards, type OwnedCard } from '../../testing/inMemoryCards'
import type { AnswerReviewDependencies } from '../application/answerReview'
import type { PendingReview } from '../domain/PendingReview'
import type { PendingReviewRepository } from '../domain/PendingReviewRepository'
import { recognitionChoicesOf } from '../domain/recognitionChoicesOf'
import { inMemoryPendingReviews } from './inMemoryPendingReviews'
import { type InMemoryReviewLog, inMemoryReviewLog } from './inMemoryReviewLog'

export const MILLISECONDS_PER_MINUTE = 60_000

export const lessonFinish = Instant.fromEpochMilliseconds(1_794_301_200_000)

export const minutesAfterFinish = (minutes: number): Instant =>
  Instant.fromEpochMilliseconds(lessonFinish.epochMilliseconds + minutes * MILLISECONDS_PER_MINUTE)

export const frozenClock = (instant: Instant): Clock => ({ now: () => instant })

export const learner = 'player-1'

export const headwords = ['home', 'school', 'work', 'money', 'food', 'foot', 'house']

export const reviewedAtEachDue = (ratings: ReadonlyArray<MemoryRating>): MemoryCard =>
  ratings.reduce((card, rating) => {
    const dueAt = dueInstantOf(card, defaultMemoryTerms)
    assert(dueAt.ok)
    const next = reviewMemoryCard(card, rating, dueAt.value, defaultMemoryTerms)
    assert(next.ok)
    return next.value
  }, MemoryCard.entered(lessonFinish))

export const dueAtOf = (card: MemoryCard): Instant => {
  const dueAt = dueInstantOf(card, defaultMemoryTerms)
  assert(dueAt.ok)
  return dueAt.value
}

export const cardsOfLessonOne: ReadonlyArray<HeldCard> = lessonOne.words.map(({ id }) => ({
  wordId: id,
  card: MemoryCard.entered(lessonFinish),
}))

export const choiceIdOf = (askedWordId: string, chosenWordId: string, card: MemoryCard): string => {
  const choice = recognitionChoicesOf(
    askedWordId,
    lessonOne,
    card,
    heldCardsOf(cardsOfLessonOne),
  ).find(({ wordId }) => wordId === chosenWordId)
  assert(choice !== undefined)
  return choice.choiceId
}

export const ownedBy = (wordId: string, card: MemoryCard): OwnedCard => ({
  playerId: learner,
  wordId,
  card,
})

export const recallCard = reviewedAtEachDue(['good', 'good'])

export const firstRecallDoneCard = reviewedAtEachDue(['good', 'good', 'good'])

export const retainedCard = reviewedAtEachDue(['good', 'good', 'good', 'good'])

export const MILLISECONDS_PER_HOUR = 3_600_000

export const hoursAfter = (instant: Instant, hours: number): Instant =>
  Instant.fromEpochMilliseconds(instant.epochMilliseconds + hours * MILLISECONDS_PER_HOUR)

export const lastRecallAt = dueAtOf(firstRecallDoneCard)

export const retainedExceptSchool = (schoolCard: MemoryCard): ReadonlyArray<OwnedCard> => [
  ownedBy('home', retainedCard),
  ownedBy('work', retainedCard),
  ownedBy('money', retainedCard),
  ownedBy('food', retainedCard),
  ownedBy('school', schoolCard),
]

export type AnswerReviewFixture = {
  readonly retainedLessons: RetainedLessonRepository
  readonly cards: InMemoryCards
  readonly pendingReviews: PendingReviewRepository
  readonly reviewLog: InMemoryReviewLog
  readonly dependencies: AnswerReviewDependencies
}

export const arrange = (
  owned: ReadonlyArray<OwnedCard>,
  now: Instant,
  starts: ReadonlyArray<BandStart> = [],
): AnswerReviewFixture => {
  const retainedLessons = inMemoryRetainedLessons([])
  const cards = inMemoryCards(owned)
  const pendingReviews = inMemoryPendingReviews()
  const reviewLog = inMemoryReviewLog()
  const dependencies = {
    cards,
    pendingReviews,
    reviewLog,
    lessons: inMemoryLessons([lessonOne], headwords),
    bandStarts: inMemoryBandStarts(starts.map((start) => ({ playerId: learner, start }))),
    bands: inMemoryBands([{ band: 1, lessonIds: [lessonOne.id], words: bandWordsOfLessonOne }]),
    clock: frozenClock(now),
    terms: defaultMemoryTerms,
    retainedLessons,
  }
  return { retainedLessons, cards, pendingReviews, reviewLog, dependencies }
}

export const bandWordsOfLessonOne = lessonOne.words.map(({ acceptedForms }) => ({
  headword: acceptedForms[0],
  isChrome: false,
}))

export const schoolReleasedAt = (releasedAt: Instant): BandStart => ({
  band: 1,
  startedAt: lessonFinish,
  heldOutWords: ['school'],
  checks: [{ kind: 'skipped', week: 24, skippedAt: releasedAt }],
})

export const lessonWithALaterFrame: Lesson = {
  ...lessonOne,
  words: lessonOne.words.map((word) =>
    word.id === 'school'
      ? {
          ...word,
          frames: [
            word.frames[0],
            {
              frame: 'My school is new.',
              gappedFrame: 'My ____ is new.',
              fromLessonId: 'lesson-2',
            },
          ],
        }
      : word,
  ),
}

export const shownAs = (shownFrame: string): PendingReview => ({
  hintShown: false,
  nearMissAnswer: null,
  shownFrame,
})

export const heldCardOf = (cards: ReturnType<typeof inMemoryCards>, wordId: string): HeldCard => {
  const held = cards.heldCardOf(learner, wordId)
  assert(held !== undefined)
  return held
}

export const retainedLessonsOf = async (
  retainedLessons: RetainedLessonRepository,
): Promise<ReadonlyArray<RetainedLesson>> => {
  const stored = await retainedLessons.retainedLessonsOf(learner)
  assert(stored.ok)
  return stored.value
}

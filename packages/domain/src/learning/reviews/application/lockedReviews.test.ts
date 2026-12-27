import { assert, describe, expect, it } from 'vitest'
import { signedUpAccountsOf } from '#account/testing/signedUpAccountsOf'
import type { LessonLibrary, ShelvedLesson } from '#content/domain/LessonLibrary'
import type { MemoryCard } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { inMemoryPlacements } from '#placement/testing/inMemoryPlacements'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { inMemoryBands } from '../../curriculum/testing/inMemoryBands'
import { inMemoryLessons } from '../../curriculum/testing/inMemoryLessons'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import { inMemoryFrames } from '../../frames/testing/inMemoryFrames'
import { inMemoryRetainedLessons } from '../../retention/testing/inMemoryRetainedLessons'
import { inMemoryCards } from '../../testing/inMemoryCards'
import type { ReviewStores } from '../domain/ReviewStores'
import {
  dueAtOf,
  firstRecallDoneCard,
  frozenClock,
  headwords,
  learner,
  ownedBy,
  recallCard,
} from '../testing/answerReviewFixtures'
import { inMemoryPendingReviews } from '../testing/inMemoryPendingReviews'
import { inMemoryReviewLog } from '../testing/inMemoryReviewLog'
import { RequestReviewHint } from './RequestReviewHint'
import { ServeDueReviews } from './ServeDueReviews'
import { SubmitReviewAnswer } from './SubmitReviewAnswer'
import { SubmitSentenceGrade } from './SubmitSentenceGrade'

const shelvedLessonOne: ShelvedLesson = { ...lessonOne, theme: 'Around town', topic: 'dayToDay' }

const lessonOneLibrary: LessonLibrary = {
  ...inMemoryLessons([lessonOne], headwords),
  ...inMemoryBands([]),
  ...inMemoryFrames([], new Map()),
  placementWordsOf: () => [],
  texts: () => [],
  textTokensOf: () => undefined,
  feedbackBudget: () => ({ requestsPerPlayer: 20, requestsPerGame: 200 }),
  callBudget: () => ({ callsPerPlayer: 4, callsPerGame: 6 }),
  lessons: () => [shelvedLessonOne],
  chromeLessons: () => [shelvedLessonOne],
  keepGoingTerms: () => ({ wordsPerRead: 10, secondsBeforeDue: 3_600 }),
  keptSecondsBeforeDue: () => 28_800,
  wordsToWorkOnTerms: () => ({ misses: 2, lastReviews: 6, wordsPerRead: 10 }),
}

const learnerHolding = (schoolCard: MemoryCard) => {
  const touched: Array<string> = []
  const cards = inMemoryCards([ownedBy('school', schoolCard)])
  const stores: ReviewStores = {
    accounts: {
      ...signedUpAccountsOf([learner]),
      lockPlayer: async (playerId) => {
        touched.push(`lock ${playerId}`)
      },
    },
    cards: {
      ...cards,
      cardsOf: (playerId) => {
        touched.push('cards')
        return cards.cardsOf(playerId)
      },
    },
    placements: inMemoryPlacements([]),
    pendingReviews: inMemoryPendingReviews(),
    reviewLog: inMemoryReviewLog(),
    retainedLessons: inMemoryRetainedLessons([]),
  }
  const dependencies = {
    unitOfWork: inMemoryUnitOfWork(stores),
    clock: frozenClock(dueAtOf(schoolCard)),
    lessons: lessonOneLibrary,
    memoryTerms: defaultMemoryTerms,
  }
  const firstTouchesOf = async <T>(work: () => Promise<T>) => {
    touched.length = 0
    const answered = await work()
    return { answered, firstTouches: touched.slice(0, 2) }
  }
  return { dependencies, firstTouchesOf }
}

const lockedThenRead = [`lock ${learner}`, 'cards']

describe("the reviews inside the player's lock", () => {
  it("a player is served, answers and gets a hint inside the player's lock", async () => {
    const { dependencies, firstTouchesOf } = learnerHolding(recallCard)

    const served = await firstTouchesOf(() =>
      new ServeDueReviews(dependencies).execute({ playerId: learner }),
    )
    const hinted = await firstTouchesOf(() =>
      new RequestReviewHint(dependencies).execute({ playerId: learner, wordId: 'school' }),
    )
    const answered = await firstTouchesOf(() =>
      new SubmitReviewAnswer(dependencies).execute({
        playerId: learner,
        wordId: 'school',
        answer: 'school',
      }),
    )

    assert(served.answered.ok && hinted.answered.ok && answered.answered.ok)
    expect(served.answered.value.due.map(({ wordId }) => wordId)).toEqual(['school'])
    expect(hinted.answered.value).toEqual({ words: [{ firstLetter: 's', letterCount: 6 }] })
    expect(answered.answered.value.answered.kind).toBe('rated')
    expect([served, hinted, answered].map(({ firstTouches }) => firstTouches)).toEqual([
      lockedThenRead,
      lockedThenRead,
      lockedThenRead,
    ])
  })

  it("a typed sentence is compared, read again and graded inside the player's lock", async () => {
    const { dependencies, firstTouchesOf } = learnerHolding(firstRecallDoneCard)
    const reading = { playerId: learner }
    const school = { playerId: learner, wordId: 'school' }
    await new ServeDueReviews(dependencies).execute(reading)

    const compared = await firstTouchesOf(() =>
      new SubmitReviewAnswer(dependencies).execute({ ...school, answer: 'I walk school.' }),
    )
    const readAgain = await firstTouchesOf(() => new ServeDueReviews(dependencies).execute(reading))
    const graded = await firstTouchesOf(() =>
      new SubmitSentenceGrade(dependencies).execute({ ...school, grade: 'close' }),
    )

    assert(compared.answered.ok && readAgain.answered.ok && graded.answered.ok)
    assert(compared.answered.value.answered.kind === 'compared')
    expect(readAgain.answered.value.due).toMatchObject([
      { prompt: { mode: 'sentence', comparison: compared.answered.value.answered.comparison } },
    ])
    expect(graded.answered.value.answered).toMatchObject({ kind: 'rated', rating: 'hard' })
    expect([compared, readAgain, graded].map(({ firstTouches }) => firstTouches)).toEqual([
      lockedThenRead,
      lockedThenRead,
      lockedThenRead,
    ])
  })
})

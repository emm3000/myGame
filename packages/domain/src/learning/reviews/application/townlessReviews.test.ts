import { assert, describe, expect, it } from 'vitest'
import { signedUpAccountsOf } from '#account/testing/signedUpAccountsOf'
import type { LessonLibrary } from '#content/domain/LessonLibrary'
import { inMemoryBandStarts } from '#holdout/testing/inMemoryBandStarts'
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
  bandWordsOfLessonOne,
  dueAtOf,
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

const shelvedLessonOne = { ...lessonOne, theme: 'Around town' }

const lessonOneLibrary: LessonLibrary = {
  ...inMemoryLessons([lessonOne], headwords),
  ...inMemoryBands([{ band: 1, lessonIds: [lessonOne.id], words: bandWordsOfLessonOne }]),
  ...inMemoryFrames([], new Map()),
  placementWordsOf: () => [],
  texts: () => [],
  textTokensOf: () => undefined,
  feedbackBudget: () => ({ requestsPerPlayer: 20, requestsPerGame: 200 }),
  lessons: () => [shelvedLessonOne],
  chromeLessons: () => [shelvedLessonOne],
  keepGoingTerms: () => ({ wordsPerRead: 10, secondsBeforeDue: 3_600 }),
}

const learnerWithNoTown = () => {
  const touched: Array<string> = []
  const cards = inMemoryCards([ownedBy('school', recallCard)])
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
    bandStarts: inMemoryBandStarts([]),
    pendingReviews: inMemoryPendingReviews(),
    reviewLog: inMemoryReviewLog(),
    retainedLessons: inMemoryRetainedLessons([]),
  }
  const dependencies = {
    unitOfWork: inMemoryUnitOfWork(stores),
    clock: frozenClock(dueAtOf(recallCard)),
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

describe('the reviews of a learner with no town', () => {
  it("a player with no town is served, answers and gets a hint inside the player's lock", async () => {
    const { dependencies, firstTouchesOf } = learnerWithNoTown()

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
})

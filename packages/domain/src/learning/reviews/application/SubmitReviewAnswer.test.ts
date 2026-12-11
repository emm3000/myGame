import { assert, describe, expect, it } from 'vitest'
import { signedUpAccountsOf } from '#account/testing/signedUpAccountsOf'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { inMemoryEarnedSkills } from '#town/testing/inMemoryEarnedSkills'
import { inMemoryTownNews } from '#town/testing/inMemoryTownNews'
import { inMemoryTownStores, townNewsOver } from '#town/testing/inMemoryTownStores'
import { inMemoryTowns } from '#town/testing/inMemoryTowns'
import { townOf } from '#town/testing/townFixtures'
import { inMemoryBands } from '../../curriculum/testing/inMemoryBands'
import { inMemoryLessons } from '../../curriculum/testing/inMemoryLessons'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import { inMemoryCards } from '../../testing/inMemoryCards'
import {
  bandWordsOfLessonOne,
  firstRecallDoneCard,
  frozenClock,
  headwords,
  hoursAfter,
  lastRecallAt,
  learner,
  retainedExceptSchool,
} from '../testing/answerReviewFixtures'
import { SubmitReviewAnswer } from './SubmitReviewAnswer'

const lessonOneLibrary = {
  ...inMemoryLessons([lessonOne], headwords),
  ...inMemoryBands([{ band: 1, lessonIds: [lessonOne.id], words: bandWordsOfLessonOne }]),
}

const arrangeTownAndNews = () => {
  const farmingTown = townOf({
    area: 2,
    buildingLevels: { farm: 2 },
    storedAt: hoursAfter(lastRecallAt, -5),
  })
  const towns = inMemoryTowns([farmingTown], inMemoryEarnedSkills([]))
  const news = inMemoryTownNews()
  const stores = inMemoryTownStores({
    accounts: signedUpAccountsOf([learner]),
    cards: inMemoryCards(retainedExceptSchool(firstRecallDoneCard)),
    towns,
    townNews: townNewsOver(news),
  })
  const submitReviewAnswer = new SubmitReviewAnswer({
    unitOfWork: inMemoryUnitOfWork(stores),
    clock: frozenClock(lastRecallAt),
    lessons: lessonOneLibrary,
    memoryTerms: defaultMemoryTerms,
  })
  return { farmingTown, towns, news, submitReviewAnswer }
}

describe('SubmitReviewAnswer', () => {
  it('a review re-bases no town and writes no Town News', async () => {
    const { farmingTown, towns, news, submitReviewAnswer } = arrangeTownAndNews()

    const submitted = await submitReviewAnswer.execute({
      playerId: learner,
      wordId: 'school',
      answer: 'school',
    })

    assert(submitted.ok)
    expect([towns.storedTownOf(learner), news.recordedEventsOf(farmingTown.id)]).toEqual([
      farmingTown,
      [],
    ])
  })
})

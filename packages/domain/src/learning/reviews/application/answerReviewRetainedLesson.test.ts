import { assert, describe, expect, it } from 'vitest'
import { MemoryCard } from '#memory/domain/MemoryCard'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import {
  arrange,
  dueAtOf,
  firstRecallDoneCard,
  frozenClock,
  lastRecallAt,
  learner,
  minutesAfterFinish,
  ownedBy,
  recallCard,
  retainedCard,
  retainedExceptSchool,
  retainedLessonsOf,
  schoolReleasedAt,
} from '../testing/answerReviewFixtures'
import { answerReview } from './answerReview'

const lessonOneRetained = { lessonId: lessonOne.id, retainedAt: lastRecallAt }

describe('answerReview', () => {
  it('a review that retains a lesson stores it once with that instant', async () => {
    const { retainedLessons, dependencies } = arrange(
      retainedExceptSchool(firstRecallDoneCard),
      lastRecallAt,
    )
    await answerReview({ playerId: learner, wordId: 'school', answer: 'school' }, dependencies)
    const later = { ...dependencies, clock: frozenClock(dueAtOf(retainedCard)) }

    const answered = await answerReview(
      { playerId: learner, wordId: 'home', answer: 'home' },
      later,
    )

    assert(answered.ok && answered.value.kind === 'rated')
    expect(answered.value.retainedLesson).toBeUndefined()
    expect(await retainedLessonsOf(retainedLessons)).toEqual([lessonOneRetained])
  })

  it('answers the lesson its review retained', async () => {
    const { dependencies } = arrange(retainedExceptSchool(firstRecallDoneCard), lastRecallAt)

    const answered = await answerReview(
      { playerId: learner, wordId: 'school', answer: 'school' },
      dependencies,
    )

    expect(answered).toMatchObject({ ok: true, value: { retainedLesson: lessonOneRetained } })
  })

  it('a later wrong answer takes no retained lesson back', async () => {
    const { retainedLessons, dependencies } = arrange(
      retainedExceptSchool(firstRecallDoneCard),
      lastRecallAt,
    )
    await answerReview({ playerId: learner, wordId: 'school', answer: 'school' }, dependencies)
    const lapse = { ...dependencies, clock: frozenClock(dueAtOf(retainedCard)) }

    const answered = await answerReview(
      { playerId: learner, wordId: 'home', answer: 'house' },
      lapse,
    )

    assert(answered.ok)
    expect(answered.value).toMatchObject({ kind: 'rated', rating: 'again' })
    expect(await retainedLessonsOf(retainedLessons)).toEqual([lessonOneRetained])
  })

  it('retains no released lesson', async () => {
    const { retainedLessons, dependencies } = arrange(
      retainedExceptSchool(firstRecallDoneCard),
      lastRecallAt,
      [schoolReleasedAt(minutesAfterFinish(1))],
    )

    await answerReview({ playerId: learner, wordId: 'school', answer: 'school' }, dependencies)

    expect(await retainedLessonsOf(retainedLessons)).toEqual([])
  })

  it('never holds back a lesson on its released word', async () => {
    const { dependencies } = arrange(
      [
        ownedBy('home', retainedCard),
        ownedBy('work', retainedCard),
        ownedBy('money', retainedCard),
        ownedBy('food', firstRecallDoneCard),
        ownedBy('school', MemoryCard.entered(lastRecallAt)),
      ],
      lastRecallAt,
      [schoolReleasedAt(minutesAfterFinish(1))],
    )

    const answered = await answerReview(
      { playerId: learner, wordId: 'food', answer: 'food' },
      dependencies,
    )

    expect(answered).toMatchObject({ ok: true, value: { retainedLesson: lessonOneRetained } })
  })

  it('retains no lesson on a recall that reaches 7 days of stability within a week of the last review', async () => {
    const { retainedLessons, dependencies } = arrange(
      retainedExceptSchool(recallCard),
      dueAtOf(recallCard),
    )

    const answered = await answerReview(
      { playerId: learner, wordId: 'school', answer: 'school' },
      dependencies,
    )

    assert(answered.ok && answered.value.kind === 'rated')
    expect(answered.value.card.stored.stability).toBeGreaterThanOrEqual(7)
    expect(await retainedLessonsOf(retainedLessons)).toEqual([])
  })

  it('retains no lesson on a Hard after a hint', async () => {
    const { retainedLessons, pendingReviews, dependencies } = arrange(
      retainedExceptSchool(firstRecallDoneCard),
      lastRecallAt,
    )
    await pendingReviews.save(learner, 'school', {
      hintShown: true,
      nearMissAnswer: null,
      shownFrame: null,
    })

    await answerReview({ playerId: learner, wordId: 'school', answer: 'school' }, dependencies)

    expect(await retainedLessonsOf(retainedLessons)).toEqual([])
  })
})

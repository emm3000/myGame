import { assert, describe, expect, it } from 'vitest'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import {
  arrange,
  dueAtOf,
  firstRecallDoneCard,
  frozenClock,
  lastRecallAt,
  learner,
  recallCard,
  retainedCard,
  retainedExceptSchool,
  retainedLessonsOf,
  shownAs,
} from '../testing/answerReviewFixtures'
import { answerReview } from './answerReview'
import { gradeSentence } from './gradeSentence'

const shownSchool = shownAs('I walk to ____ every day.')

const shownHome = shownAs('We have a new ____ in this town.')

const schoolSentence = {
  playerId: learner,
  wordId: 'school',
  answer: 'I walk to school every day.',
}

const homeSentence = {
  playerId: learner,
  wordId: 'home',
  answer: 'We have a new home in this town.',
}

const arrangeLastSentence = async () => {
  const fixture = arrange(retainedExceptSchool(firstRecallDoneCard), lastRecallAt)
  await fixture.pendingReviews.save(learner, 'school', shownSchool)
  await fixture.pendingReviews.save(learner, 'home', shownHome)
  return fixture
}

const lessonOneRetained = { lessonId: lessonOne.id, retainedAt: lastRecallAt }

describe('answerReview', () => {
  it('a review that retains a lesson stores it once with that instant', async () => {
    const { retainedLessons, dependencies } = await arrangeLastSentence()
    await answerReview(schoolSentence, dependencies)
    const later = { ...dependencies, clock: frozenClock(dueAtOf(retainedCard)) }

    const answered = await answerReview(homeSentence, later)

    assert(answered.ok && answered.value.kind === 'rated')
    expect(answered.value.retainedLesson).toBeUndefined()
    expect(await retainedLessonsOf(retainedLessons)).toEqual([lessonOneRetained])
  })

  it('answers the lesson its review retained', async () => {
    const { dependencies } = await arrangeLastSentence()

    const answered = await answerReview(schoolSentence, dependencies)

    expect(answered).toMatchObject({ ok: true, value: { retainedLesson: lessonOneRetained } })
  })

  it('a later missed word takes no retained lesson back', async () => {
    const { retainedLessons, dependencies } = await arrangeLastSentence()
    await answerReview(schoolSentence, dependencies)
    const lapse = { ...dependencies, clock: frozenClock(dueAtOf(retainedCard)) }

    await answerReview({ ...homeSentence, answer: 'We have a new house in this town.' }, lapse)
    const graded = await gradeSentence(
      { playerId: learner, wordId: 'home', grade: 'missed' },
      lapse,
    )

    assert(graded.ok)
    expect(graded.value).toMatchObject({ kind: 'rated', rating: 'again' })
    expect(await retainedLessonsOf(retainedLessons)).toEqual([lessonOneRetained])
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
    const { retainedLessons, pendingReviews, dependencies } = await arrangeLastSentence()
    await pendingReviews.save(learner, 'school', { ...shownSchool, hintShown: true })

    const answered = await answerReview(schoolSentence, dependencies)

    assert(answered.ok)
    expect(answered.value).toMatchObject({ kind: 'rated', rating: 'hard' })
    expect(await retainedLessonsOf(retainedLessons)).toEqual([])
  })

  it('retains no lesson on a close sentence', async () => {
    const { retainedLessons, dependencies } = await arrangeLastSentence()
    await answerReview({ ...schoolSentence, answer: 'I walk school every day.' }, dependencies)

    const graded = await gradeSentence(
      { playerId: learner, wordId: 'school', grade: 'close' },
      dependencies,
    )

    assert(graded.ok)
    expect(graded.value.retainedLesson).toBeUndefined()
    expect(await retainedLessonsOf(retainedLessons)).toEqual([])
  })
})

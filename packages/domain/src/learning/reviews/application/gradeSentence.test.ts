import { assert, describe, expect, it } from 'vitest'
import type { MemoryCard } from '#memory/domain/MemoryCard'
import type { Instant } from '#time/Instant'
import type { PendingReview } from '../domain/PendingReview'
import type { SentenceGrade } from '../domain/SentenceGrade'
import {
  arrange,
  dueAtOf,
  firstRecallDoneCard,
  frozenClock,
  heldCardOf,
  hoursAfter,
  lastRecallAt,
  learner,
  ownedBy,
  recallCard,
  shownAs,
} from '../testing/answerReviewFixtures'
import { answerReview } from './answerReview'
import { gradeSentence } from './gradeSentence'

const shownSchool = shownAs('I walk to ____ every day.')

const waitingSchool: PendingReview = {
  ...shownSchool,
  typedSentence: 'I walk school every days',
}

const arrangeGrade = async (
  pending: PendingReview,
  card: MemoryCard = firstRecallDoneCard,
  now: Instant = lastRecallAt,
) => {
  const fixture = arrange([ownedBy('school', card)], now)
  await fixture.pendingReviews.save(learner, 'school', pending)
  const grade = (given: SentenceGrade) =>
    gradeSentence({ playerId: learner, wordId: 'school', grade: given }, fixture.dependencies)
  const written = async () => ({
    card: heldCardOf(fixture.cards, 'school').card,
    logged: fixture.reviewLog.entries(),
    pending: await fixture.pendingReviews.pendingReviewOf(learner, 'school'),
  })
  return { ...fixture, grade, written }
}

describe('gradeSentence', () => {
  it('rates a close sentence Hard, leaving the card in review', async () => {
    const { grade, written } = await arrangeGrade(waitingSchool)

    const graded = await grade('close')

    assert(graded.ok)
    expect(graded.value).toMatchObject({ rating: 'hard', sentenceGrade: 'close' })
    const { state, stability, retainedAt } = (await written()).card.stored
    expect([state, stability?.toFixed(4), retainedAt]).toEqual(['review', '32.2280', null])
  })

  it('rates a missed word Again, sending the card to relearning', async () => {
    const { grade, written } = await arrangeGrade(waitingSchool)

    const graded = await grade('missed')

    assert(graded.ok)
    expect(graded.value).toMatchObject({ rating: 'again', sentenceGrade: 'missed' })
    const { state, stability } = (await written()).card.stored
    expect([state, stability?.toFixed(4)]).toEqual(['relearning', '1.5390'])
  })

  it('logs the typed sentence as the raw answer beside its grade', async () => {
    const { grade, written } = await arrangeGrade({ ...waitingSchool, hintShown: true })

    await grade('close')

    expect((await written()).logged).toMatchObject([
      {
        format: 'sentence',
        answer: 'I walk school every days',
        hintShown: true,
        rating: 'hard',
        shownFrame: 'I walk to ____ every day.',
        sentenceGrade: 'close',
      },
    ])
  })

  it('clears the pending review once the sentence is graded', async () => {
    const { grade, written } = await arrangeGrade(waitingSchool)

    await grade('close')

    expect((await written()).pending).toBeUndefined()
  })

  it('counts the elapsed days to the grade, not to the answer', async () => {
    const { dependencies, grade: _, written } = await arrangeGrade(shownSchool)
    await answerReview(
      { playerId: learner, wordId: 'school', answer: 'I walk school every days' },
      dependencies,
    )
    const gradedAt = hoursAfter(lastRecallAt, 72)

    await gradeSentence(
      { playerId: learner, wordId: 'school', grade: 'close' },
      { ...dependencies, clock: frozenClock(gradedAt) },
    )

    expect((await written()).logged).toMatchObject([{ reviewedAt: gradedAt, elapsedDays: 14 }])
  })

  it('refuses a grade while no typed sentence waits, writing nothing', async () => {
    const { grade, written } = await arrangeGrade(shownSchool)

    const graded = await grade('close')

    expect(graded).toEqual({ ok: false, error: { kind: 'NoSentenceToGrade', wordId: 'school' } })
    expect(await written()).toEqual({
      card: firstRecallDoneCard,
      logged: [],
      pending: shownSchool,
    })
  })

  it('refuses a grade of a word recalled alone', async () => {
    const { grade } = await arrangeGrade(shownSchool, recallCard, dueAtOf(recallCard))

    expect(await grade('missed')).toEqual({
      ok: false,
      error: { kind: 'NoSentenceToGrade', wordId: 'school' },
    })
  })

  it('refuses a grade of a review not yet due', async () => {
    const early = hoursAfter(lastRecallAt, -1)
    const { grade } = await arrangeGrade(waitingSchool, firstRecallDoneCard, early)

    expect(await grade('close')).toEqual({
      ok: false,
      error: { kind: 'ReviewNotDue', wordId: 'school', dueAt: lastRecallAt },
    })
  })
})

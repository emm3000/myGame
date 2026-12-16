import { assert, describe, expect, it } from 'vitest'
import type { PendingReview } from '../domain/PendingReview'
import {
  arrange,
  firstRecallDoneCard,
  heldCardOf,
  lastRecallAt,
  learner,
  ownedBy,
  shownAs,
} from '../testing/answerReviewFixtures'
import { answerReview } from './answerReview'

const shownSchool = shownAs('I walk to ____ every day.')

const arrangeSentenceRecall = async (pending: PendingReview | undefined) => {
  const fixture = arrange([ownedBy('school', firstRecallDoneCard)], lastRecallAt)
  if (pending !== undefined) {
    await fixture.pendingReviews.save(learner, 'school', pending)
  }
  const type = (answer: string) =>
    answerReview({ playerId: learner, wordId: 'school', answer }, fixture.dependencies)
  const written = async () => ({
    card: heldCardOf(fixture.cards, 'school').card,
    logged: fixture.reviewLog.entries(),
    pending: await fixture.pendingReviews.pendingReviewOf(learner, 'school'),
  })
  return { ...fixture, type, written }
}

describe('answerReview of a sentence recall', () => {
  it('rates the same sentence Good', async () => {
    const { type } = await arrangeSentenceRecall(shownSchool)

    const answered = await type('i walk to school every day')

    assert(answered.ok)
    expect(answered.value).toMatchObject({ kind: 'rated', rating: 'good', sentenceGrade: null })
  })

  it('rates the same sentence after a hint Hard', async () => {
    const { type } = await arrangeSentenceRecall({ ...shownSchool, hintShown: true })

    const answered = await type('I walk to school every day.')

    assert(answered.ok)
    expect(answered.value).toMatchObject({ kind: 'rated', rating: 'hard', sentenceGrade: null })
  })

  it('rates the same sentence Good when only a near-miss of an earlier recall is pending', async () => {
    const { type } = await arrangeSentenceRecall({ ...shownSchool, nearMissAnswer: 'shcool' })

    const answered = await type('I walk to school every day.')

    assert(answered.ok)
    expect(answered.value).toMatchObject({ kind: 'rated', rating: 'good', sentenceGrade: null })
  })

  it('hands over the whole frame of the same sentence, as the content writes it', async () => {
    const { type } = await arrangeSentenceRecall(shownSchool)

    const answered = await type('i walk to school every day')

    assert(answered.ok && answered.value.kind === 'rated')
    expect(answered.value.matchedFrame).toBe('I walk to school every day.')
  })

  it('hands over the whole frame of the same sentence after a hint', async () => {
    const { type } = await arrangeSentenceRecall({ ...shownSchool, hintShown: true })

    const answered = await type('i walk to school every day')

    assert(answered.ok && answered.value.kind === 'rated')
    expect(answered.value.matchedFrame).toBe('I walk to school every day.')
  })

  it('logs the same sentence as it was typed, with no grade', async () => {
    const { type, written } = await arrangeSentenceRecall(shownSchool)

    await type('i walk to school every day')

    expect((await written()).logged).toMatchObject([
      {
        format: 'sentence',
        answer: 'i walk to school every day',
        shownFrame: 'I walk to ____ every day.',
        sentenceGrade: null,
      },
    ])
  })

  it('answers a different sentence with its comparison', async () => {
    const { type } = await arrangeSentenceRecall(shownSchool)

    const answered = await type('I walk school every days')

    assert(answered.ok && answered.value.kind === 'compared')
    const { word, frame, typed } = answered.value.comparison
    expect({
      word,
      missed: frame.filter(({ isMissed }) => isMissed).map(({ text }) => text),
      extra: typed.filter(({ isExtra }) => isExtra).map(({ text }) => text),
    }).toEqual({ word: 'school', missed: ['to', 'day'], extra: ['days'] })
  })

  it('rates nothing at a comparison, keeping the typed sentence on the pending review', async () => {
    const { type, written } = await arrangeSentenceRecall({ ...shownSchool, hintShown: true })

    await type('I walk school every days')

    expect(await written()).toEqual({
      card: firstRecallDoneCard,
      logged: [],
      pending: { ...shownSchool, hintShown: true, typedSentence: 'I walk school every days' },
    })
  })

  it('refuses a second sentence while the first waits for its grade, writing nothing', async () => {
    const waiting = { ...shownSchool, typedSentence: 'I walk school every days' }
    const { type, written } = await arrangeSentenceRecall(waiting)

    const answered = await type('I walk to school every day.')

    expect(answered).toEqual({
      ok: false,
      error: { kind: 'SentenceAwaitingGrade', wordId: 'school' },
    })
    expect(await written()).toEqual({ card: firstRecallDoneCard, logged: [], pending: waiting })
  })

  it('refuses a sentence no read has shown a frame for, writing nothing', async () => {
    const { type, written } = await arrangeSentenceRecall(undefined)

    const answered = await type('I walk to school every day.')

    expect(answered).toEqual({ ok: false, error: { kind: 'FrameNotShown', wordId: 'school' } })
    expect(await written()).toEqual({ card: firstRecallDoneCard, logged: [], pending: undefined })
  })

  it("refuses a sentence whose shown frame is none of the word's, writing nothing", async () => {
    const shownElsewhere = shownAs('My ____ is new.')
    const { type, written } = await arrangeSentenceRecall(shownElsewhere)

    const answered = await type('My school is new.')

    expect(answered).toEqual({ ok: false, error: { kind: 'FrameNotShown', wordId: 'school' } })
    expect(await written()).toEqual({
      card: firstRecallDoneCard,
      logged: [],
      pending: shownElsewhere,
    })
  })
})

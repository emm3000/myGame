import { assert, describe, expect, it } from 'vitest'
import { MemoryCard } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { reviewMemoryCard } from '#memory/domain/reviewMemoryCard'
import { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import { heldCardsOf } from '../../domain/HeldCards'
import type { Lesson } from '../../domain/Lesson'
import { readableWordsOf } from './readableWordsOf'

const enteredAt = Instant.fromEpochMilliseconds(Date.parse('2026-11-10T09:00:00Z'))

const lesson: Lesson = {
  id: 'lesson-1',
  durationSeconds: 300,
  requiredSchoolLevel: 1,
  skill: { resource: 'food', ratePercent: 5 },
  words: ['home', 'school'].map((lemma) => ({
    id: lemma,
    acceptedForms: [lemma],
    gloss: `gloss of ${lemma}`,
    definition: `definition of gloss of ${lemma}`,
    frames: [{ frame: `A frame of ${lemma}.`, gappedFrame: 'A frame of ____.' }],
  })),
}

const unreviewed = (wordId: string): HeldCard => ({
  wordId,
  card: MemoryCard.entered(enteredAt),
})

const reviewed = (wordId: string): HeldCard => {
  const card = reviewMemoryCard(
    MemoryCard.entered(enteredAt),
    'good',
    enteredAt,
    defaultMemoryTerms,
  )
  assert(card.ok)
  return { wordId, card: card.value }
}

const idsOf = (words: ReturnType<typeof readableWordsOf>): ReadonlyArray<string> =>
  words.map(({ id }) => id)

describe('readableWordsOf', () => {
  it('reads nothing of a lesson with no card', () => {
    expect(readableWordsOf(lesson, [], new Map())).toEqual([])
  })

  it('reads a word whose card has no review', () => {
    expect(idsOf(readableWordsOf(lesson, [], heldCardsOf([unreviewed('school')])))).toEqual([
      'school',
    ])
  })

  it('stops reading a word at its first review', () => {
    expect(
      idsOf(readableWordsOf(lesson, [], heldCardsOf([reviewed('home'), unreviewed('school')]))),
    ).toEqual(['school'])
  })

  it('never reads a held-out word', () => {
    const cards = [unreviewed('home'), unreviewed('school')]

    expect(idsOf(readableWordsOf(lesson, ['home'], heldCardsOf(cards)))).toEqual(['school'])
  })
})

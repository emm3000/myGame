import { assert, describe, expect, it } from 'vitest'
import { MemoryCard, type StoredMemoryCard } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { Instant } from '#time/Instant'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson, WordId } from '../../domain/Lesson'
import type { KeptWordTerms } from '../../reviews/domain/wordsKeptForReviewOf'
import type { RepliedCall } from './Call'
import { callPhrasesOf } from './callPhrasesOf'
import type { Story } from './Story'

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const enteredAt = instantOf('2026-12-01T09:00:00Z')
const reviewedAt = instantOf('2026-12-20T09:00:00Z')
const readAt = instantOf('2026-12-20T10:00:00Z')

const terms: KeptWordTerms = { memory: defaultMemoryTerms, keptSecondsBeforeDue: 28_800 }

const storyOf = (...lemmas: ReadonlyArray<string>): Story => ({
  id: 'the-demo-moved',
  firstLine: 'What happened?',
  units: lemmas.map((lemma) => ({ wordId: lemma, forms: [lemma], allowsWordsBetween: false })),
})

const lessonOf = (id: string, ...lemmas: ReadonlyArray<string>): Lesson => ({
  id,
  words: lemmas.map((lemma) => ({
    id: lemma,
    acceptedForms: [lemma],
    gloss: `es-${lemma}`,
    definition: `the meaning of ${lemma}`,
    frames: [{ frame: `We ${lemma}.`, gappedFrame: 'We ____.' }],
  })),
})

const heldOf = (wordId: WordId, stored: StoredMemoryCard): HeldCard => {
  const card = MemoryCard.restore(stored)
  assert(card.ok)
  return { wordId, card: card.value }
}

const reviewed = {
  difficulty: 5,
  lastReviewAt: reviewedAt,
  lastRating: 'good',
  enteredAt,
  retainedAt: null,
} as const

const recalled = (wordId: WordId): HeldCard =>
  heldOf(wordId, { ...reviewed, state: 'review', step: null, stability: 3 })

const holding = (wordId: WordId): HeldCard =>
  heldOf(wordId, { ...reviewed, state: 'review', step: null, stability: 12 })

const retained = (wordId: WordId): HeldCard =>
  heldOf(wordId, {
    ...reviewed,
    state: 'review',
    step: null,
    stability: 40,
    retainedAt: reviewedAt,
  })

const recognized = (wordId: WordId): HeldCard =>
  heldOf(wordId, { ...reviewed, state: 'learning', step: 1, stability: 3 })

const keptForItsReview = (wordId: WordId): HeldCard =>
  heldOf(wordId, {
    ...reviewed,
    state: 'review',
    step: null,
    stability: 1,
    lastReviewAt: instantOf('2026-12-19T12:00:00Z'),
  })

const story = storyOf('run out', 'find out', 'come up', 'work out')

const lessons = [
  lessonOf('lesson-1', 'find out', 'come up'),
  lessonOf('lesson-2', 'work out', 'run out'),
]

const repliedCallOf = (iso: string, ...phraseWordIds: ReadonlyArray<WordId>): RepliedCall => ({
  playerId: 'player-1',
  phraseWordIds,
  firstReplyAt: instantOf(iso),
})

const everyUnitRecalled = [
  recalled('find out'),
  recalled('come up'),
  recalled('work out'),
  recalled('run out'),
]

const phrasesAfter = (
  repliedCalls: ReadonlyArray<RepliedCall>,
  cards: ReadonlyArray<HeldCard>,
): ReadonlyArray<WordId> | string => {
  const phrases = callPhrasesOf(story, { lessons, cards, repliedCalls }, readAt, terms)
  return phrases.ok ? phrases.value.map(({ wordId }) => wordId) : phrases.error.kind
}

const phrasesFor = (...cards: ReadonlyArray<HeldCard>): ReadonlyArray<WordId> | string =>
  phrasesAfter([], cards)

describe('callPhrasesOf', () => {
  it('asks for units at recall, hold or retained', () => {
    expect(phrasesFor(recalled('find out'), holding('come up'), retained('work out'))).toEqual([
      'find out',
      'come up',
      'work out',
    ])
  })

  it('asks for no unit the learner only recognizes', () => {
    expect(
      phrasesFor(
        recognized('find out'),
        recalled('come up'),
        recalled('work out'),
        recalled('run out'),
      ),
    ).not.toContain('find out')
  })

  it('asks for no unit kept for its review', () => {
    expect(
      phrasesFor(
        keptForItsReview('find out'),
        recalled('come up'),
        recalled('work out'),
        recalled('run out'),
      ),
    ).not.toContain('find out')
  })

  it('refuses a call with fewer than three units to ask for', () => {
    expect(phrasesFor(recalled('find out'), recalled('come up'))).toBe('NotEnoughCallPhrases')
  })

  it("asks for the first three in the curriculum's order", () => {
    expect(
      phrasesFor(
        recalled('run out'),
        recalled('work out'),
        recalled('come up'),
        recalled('find out'),
      ),
    ).toEqual(['find out', 'come up', 'work out'])
  })
  it('asks first for the phrases no call asked for', () => {
    const earlier = repliedCallOf('2026-12-18T09:00:00Z', 'find out', 'come up')

    expect(phrasesAfter([earlier], everyUnitRecalled)).toEqual(['work out', 'run out', 'find out'])
  })

  it('asks next for the phrases asked for longest ago', () => {
    const latest = repliedCallOf('2026-12-19T09:00:00Z', 'find out', 'come up')
    const oldest = repliedCallOf('2026-12-17T09:00:00Z', 'work out', 'run out')

    expect(phrasesAfter([latest, oldest], everyUnitRecalled)).toEqual([
      'work out',
      'run out',
      'find out',
    ])
  })

  it('counts a phrase of two calls as asked for at the later one', () => {
    const latest = repliedCallOf('2026-12-19T09:00:00Z', 'find out')
    const middle = repliedCallOf('2026-12-18T09:00:00Z', 'come up', 'work out', 'run out')
    const oldest = repliedCallOf('2026-12-17T09:00:00Z', 'find out')

    expect(phrasesAfter([latest, middle, oldest], everyUnitRecalled)).toEqual([
      'come up',
      'work out',
      'run out',
    ])
  })
})

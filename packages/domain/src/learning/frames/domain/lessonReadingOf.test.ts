import { assert, describe, expect, it } from 'vitest'
import type { DomainError } from '#DomainError'
import { MemoryCard } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import type { Result } from '#Result'
import { Instant } from '#time/Instant'
import type { Band } from '../../curriculum/domain/Band'
import { inMemoryBands } from '../../curriculum/testing/inMemoryBands'
import { inMemoryLessons } from '../../curriculum/testing/inMemoryLessons'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import type { HeldCard } from '../../domain/HeldCard'
import { heldCardsOf } from '../../domain/HeldCards'
import type { LessonId, WordId } from '../../domain/Lesson'
import { inMemoryFrames } from '../testing/inMemoryFrames'
import { type LessonReading, lessonReadingOf } from './lessonReadingOf'

const EIGHT_HOURS_IN_SECONDS = 28_800

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const enteredAt = instantOf('2026-12-10T09:00:00Z')

const readAt = instantOf('2026-12-18T12:00:00Z')

const wordIdsOfLessonOne = lessonOne.words.map(({ id }) => id)

const lessons = {
  ...inMemoryLessons([lessonOne], []),
  ...inMemoryBands([{ band: 1, lessonIds: ['lesson-1'], words: [] }]),
  ...inMemoryFrames(
    lessonOne.words.map(({ id, frames: [{ frame, gappedFrame }] }) => {
      const [before = '', after = ''] = gappedFrame.split('____')
      return {
        wordId: id,
        frame,
        tokens: [
          { text: before, wordId: null },
          { text: id, wordId: id },
          { text: after, wordId: null },
        ].filter(({ text }) => text !== ''),
      }
    }),
    new Map(),
  ),
}

const reviewedCard = (wordId: WordId, lastReviewAt: Instant): HeldCard => {
  const card = MemoryCard.restore({
    state: 'review',
    step: null,
    stability: 3,
    difficulty: 5,
    lastReviewAt,
    lastRating: 'good',
    enteredAt,
    retainedAt: null,
  })
  assert(card.ok)
  return { wordId, card: card.value }
}

const studiedCards = wordIdsOfLessonOne.map((wordId) =>
  reviewedCard(wordId, instantOf('2026-12-18T09:20:00Z')),
)

const read = (
  lessonId: LessonId,
  cards: ReadonlyArray<HeldCard>,
  placedOutBands: ReadonlyArray<Band> = [],
): Result<LessonReading, DomainError> =>
  lessonReadingOf(
    lessonId,
    { cards: heldCardsOf(cards), placedOutBands, scaffold: 'es', lessons },
    readAt,
    { memory: defaultMemoryTerms, keptSecondsBeforeDue: EIGHT_HOURS_IN_SECONDS },
  )

const readingOver = (
  cards: ReadonlyArray<HeldCard>,
  placedOutBands: ReadonlyArray<Band> = [],
): LessonReading => {
  const reading = read('lesson-1', cards, placedOutBands)
  assert(reading.ok)
  return reading.value
}

describe('lessonReadingOf', () => {
  it('a studied lesson answers its words in their anchor frames, each marking its word', () => {
    const { words } = readingOver(studiedCards)

    expect(
      words.map(({ wordId, word, support, frame }) => ({
        wordId,
        word,
        support,
        frame: frame.map(({ text, isReadWord }) => (isReadWord ? `[${text}]` : text)).join(''),
      })),
    ).toEqual([
      {
        wordId: 'home',
        word: 'home',
        support: { shown: 'beside', text: 'hogar', language: 'es' },
        frame: 'We have a new [home] in this town.',
      },
      {
        wordId: 'school',
        word: 'school',
        support: { shown: 'beside', text: 'escuela', language: 'es' },
        frame: 'I walk to [school] every day.',
      },
      {
        wordId: 'work',
        word: 'work',
        support: { shown: 'beside', text: 'trabajar', language: 'es' },
        frame: 'They [work] in a big office.',
      },
      {
        wordId: 'money',
        word: 'money',
        support: { shown: 'beside', text: 'dinero', language: 'es' },
        frame: 'I do not have much [money].',
      },
      {
        wordId: 'food',
        word: 'food',
        support: { shown: 'beside', text: 'comida', language: 'es' },
        frame: 'We buy [food] for the week.',
      },
    ])
  })

  it('a word less than 8 hours from its review is not in the answer and is counted in keptCount', () => {
    const schoolDueIn7Hours50Minutes = reviewedCard('school', instantOf('2026-12-15T19:50:00Z'))
    const workDueIn8Hours = reviewedCard('work', instantOf('2026-12-15T20:00:00Z'))

    const { words, keptCount } = readingOver([
      ...studiedCards.filter(({ wordId }) => wordId !== 'school' && wordId !== 'work'),
      schoolDueIn7Hours50Minutes,
      workDueIn8Hours,
    ])

    expect({ wordIds: words.map(({ wordId }) => wordId), keptCount }).toEqual({
      wordIds: ['home', 'work', 'money', 'food'],
      keptCount: 1,
    })
  })

  it('an unknown lesson is refused as LessonNotFound', () => {
    expect(read('lesson-999', studiedCards)).toEqual({
      ok: false,
      error: { kind: 'LessonNotFound', lessonId: 'lesson-999' },
    })
  })

  it('a lesson never studied answers every word and keeps none', () => {
    const { words, keptCount } = readingOver([])

    expect({ wordIds: words.map(({ wordId }) => wordId), keptCount }).toEqual({
      wordIds: ['home', 'school', 'work', 'money', 'food'],
      keptCount: 0,
    })
  })

  it('a lesson half entered answers the words that hold no card', () => {
    const { words } = readingOver(studiedCards.slice(0, 3))

    expect(words.map(({ wordId }) => wordId)).toEqual(['home', 'school', 'work', 'money', 'food'])
  })

  it('a lesson placed out answers its words with their support on tap', () => {
    const { words } = readingOver([], [1])

    expect(words.map(({ support }) => support.shown)).toEqual(Array(5).fill('onTap'))
  })
})

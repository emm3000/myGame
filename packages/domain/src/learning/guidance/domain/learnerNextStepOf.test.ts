import { assert, describe, expect, it } from 'vitest'
import { MemoryCard, type MemoryPlacement } from '#memory/domain/MemoryCard'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { reviewMemoryCard } from '#memory/domain/reviewMemoryCard'
import { Instant } from '#time/Instant'
import { inMemoryBands } from '../../curriculum/testing/inMemoryBands'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import { unitLessonOne } from '../../curriculum/testing/unitLessonOne'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson } from '../../domain/Lesson'
import type { Text } from '../../frames/domain/Text'
import type { LearnerNextStep } from './LearnerNextStep'
import { type LearnerStepReading, learnerNextStepOf } from './learnerNextStepOf'

const readAt = Instant.fromEpochMilliseconds(1_780_000_000_000)
const enteredAt = Instant.fromEpochMilliseconds(readAt.epochMilliseconds - 60_000)

const lessonNumbered = (number: number): Lesson => ({
  ...lessonOne,
  id: `lesson-${number}`,
  words: lessonOne.words.map((word) => ({ ...word, id: `${word.id}-${number}` })),
})

const firstLesson = lessonNumbered(1)
const secondLesson = lessonNumbered(2)
const lastLesson = lessonNumbered(4)

const curriculum = [firstLesson, secondLesson, lessonNumbered(3), lastLesson]

const bandsOfCurriculum = inMemoryBands([
  { band: 1, lessonIds: ['lesson-2', 'lesson-3'], words: [] },
  { band: 2, lessonIds: ['lesson-4'], words: [] },
])

const unreviewedCardsOf = ({ words }: Lesson): ReadonlyArray<HeldCard> =>
  words.map(({ id }) => ({ wordId: id, card: MemoryCard.entered(enteredAt) }))

const waitingCardsOf = (lesson: Lesson): ReadonlyArray<HeldCard> =>
  unreviewedCardsOf(lesson).map(({ wordId, card }) => {
    const reviewed = reviewMemoryCard(card, 'good', readAt, defaultMemoryTerms)
    assert(reviewed.ok)
    return { wordId, card: reviewed.value }
  })

const overdueCardOf = (wordId: string, placement: MemoryPlacement, stability: number): HeldCard => {
  const card = MemoryCard.restore({
    ...placement,
    stability,
    difficulty: 5,
    lastReviewAt: Instant.fromEpochMilliseconds(Date.parse('2026-01-05T09:00:00Z')),
    lastRating: 'good',
    enteredAt: Instant.fromEpochMilliseconds(Date.parse('2026-01-04T09:00:00Z')),
    retainedAt: null,
  })
  assert(card.ok)
  return { wordId, card: card.value }
}

const textFrom = (fromLessonId: string): Text => ({
  id: `text-of-${fromLessonId}`,
  fromLessonId,
  title: `The Story of ${fromLessonId}`,
  sentences: ['I live in a little old house.'],
})

const readingOf = (overrides: Partial<LearnerStepReading> = {}): LearnerStepReading => ({
  at: readAt,
  cards: [],
  placedOutBands: [],
  ...overrides,
})

const answered = (
  reading: LearnerStepReading,
  texts: ReadonlyArray<Text> = [],
  lessons: ReadonlyArray<Lesson> = curriculum,
): LearnerNextStep => {
  const step = learnerNextStepOf(reading, {
    lessons,
    texts,
    bands: bandsOfCurriculum,
    memoryTerms: defaultMemoryTerms,
  })
  assert(step.ok)
  return step.value
}

describe('learnerNextStepOf', () => {
  it('answers the due reviews first, naming the lessons whose words are read first', () => {
    const reading = readingOf({
      cards: [...unreviewedCardsOf(secondLesson), ...waitingCardsOf(firstLesson)],
    })

    expect(answered(reading)).toEqual({
      kind: 'reviews',
      count: 5,
      formats: { recognition: 5, recall: 0, sentence: 0 },
      readFirst: ['lesson-2'],
      lessonId: 'lesson-3',
    })
  })

  it('the reviews step counts its due cards by format, and the three add up to its count', () => {
    const reading = readingOf({
      cards: [
        ...unreviewedCardsOf(secondLesson),
        overdueCardOf('work', { state: 'review', step: null }, 6.9),
        overdueCardOf('school', { state: 'relearning', step: 0 }, 1),
        overdueCardOf('home', { state: 'review', step: null }, 7),
      ],
    })

    expect(answered(reading)).toMatchObject({
      count: 8,
      formats: { recognition: 5, recall: 2, sentence: 1 },
    })
  })

  it('a format no due card has counts 0', () => {
    const reading = readingOf({
      cards: [
        ...waitingCardsOf(firstLesson),
        overdueCardOf('home', { state: 'review', step: null }, 7),
      ],
    })

    expect(answered(reading)).toMatchObject({
      count: 1,
      formats: { recognition: 0, recall: 0, sentence: 1 },
    })
  })

  it('names beside the reviews the first lesson, past the bands placed out, that holds a word with no card', () => {
    const reading = readingOf({ cards: unreviewedCardsOf(firstLesson), placedOutBands: [1] })

    expect(answered(reading)).toMatchObject({ kind: 'reviews', lessonId: 'lesson-4' })
  })

  it('names beside the reviews the lesson under review while it still holds a word with no card', () => {
    const reading = readingOf({ cards: unreviewedCardsOf(firstLesson).slice(1) })

    expect(answered(reading)).toMatchObject({ kind: 'reviews', lessonId: 'lesson-1' })
  })

  it('names no lesson beside the reviews once every word holds a card', () => {
    const reading = readingOf({ cards: curriculum.flatMap(unreviewedCardsOf) })

    expect(answered(reading)).toMatchObject({ kind: 'reviews', lessonId: null })
  })

  it('names the first lesson in curriculum order, past the bands placed out, that holds a word with no card', () => {
    const [owedWord, ...heldWords] = waitingCardsOf(lastLesson)
    assert(owedWord !== undefined)
    const reading = readingOf({
      cards: [...waitingCardsOf(firstLesson), ...heldWords],
      placedOutBands: [1],
    })

    expect(answered(reading)).toEqual({ kind: 'lessonToStudy', lessonId: 'lesson-4', text: null })
  })

  it('names a unit lesson in its curriculum place, whatever bands are placed out', () => {
    const [, ...bandLessons] = curriculum
    const curriculumWithAUnitLesson = [firstLesson, unitLessonOne, ...bandLessons]
    const cards = waitingCardsOf(firstLesson)
    const placements: ReadonlyArray<LearnerStepReading['placedOutBands']> = [[], [1], [1, 2]]

    const steps = placements.map((placedOutBands) =>
      answered(readingOf({ cards, placedOutBands }), [], curriculumWithAUnitLesson),
    )

    const unitLessonToStudy = { kind: 'lessonToStudy', lessonId: 'unit-lesson-1', text: null }
    expect(steps).toEqual([unitLessonToStudy, unitLessonToStudy, unitLessonToStudy])
  })

  it('carries the newest open text beside the lesson to study', () => {
    const reading = readingOf({
      cards: [...waitingCardsOf(firstLesson), ...waitingCardsOf(secondLesson)],
    })

    expect(answered(reading, [textFrom('lesson-1'), textFrom('lesson-2')])).toEqual({
      kind: 'lessonToStudy',
      lessonId: 'lesson-3',
      text: {
        id: 'text-of-lesson-2',
        title: 'The Story of lesson-2',
        fromLessonId: 'lesson-2',
      },
    })
  })

  it('answers caughtUp with lessonsDone once no lesson holds a word with no card', () => {
    const reading = readingOf({ cards: curriculum.flatMap(waitingCardsOf) })

    expect(answered(reading, [textFrom('lesson-1'), textFrom('lesson-4')])).toEqual({
      kind: 'caughtUp',
      reason: 'lessonsDone',
      text: {
        id: 'text-of-lesson-4',
        title: 'The Story of lesson-4',
        fromLessonId: 'lesson-4',
      },
    })
  })
})

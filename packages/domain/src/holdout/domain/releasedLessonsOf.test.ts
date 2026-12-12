import { describe, expect, it } from 'vitest'
import type { Band } from '#learning/curriculum/domain/Band'
import { inMemoryBands } from '#learning/curriculum/testing/inMemoryBands'
import { inMemoryLessons } from '#learning/curriculum/testing/inMemoryLessons'
import { lessonOne } from '#learning/curriculum/testing/lessonOne'
import type { HeldCard } from '#learning/domain/HeldCard'
import type { Lesson, LessonWord } from '#learning/domain/Lesson'
import { MemoryCard } from '#memory/domain/MemoryCard'
import { Instant } from '#time/Instant'
import { plainTownSettings } from '#town/testing/townCatalogOf'
import type { BandStart } from './BandStart'
import type { HoldoutCheck } from './HoldoutCheck'
import { releasedLessonsOf } from './releasedLessonsOf'

const MILLISECONDS_PER_WEEK = 7 * 24 * 3_600_000

const bandStartedAt = Instant.fromEpochMilliseconds(
  plainTownSettings.seasons.epoch.epochMilliseconds + 3_600_000,
)

const weeksAfterStart = (weeks: number, extraMilliseconds = 0): Instant =>
  Instant.fromEpochMilliseconds(
    bandStartedAt.epochMilliseconds + weeks * MILLISECONDS_PER_WEEK + extraMilliseconds,
  )

const wordOf = (lemma: string): LessonWord => ({
  id: lemma.includes(' ') ? `unit-${lemma.replace(' ', '-')}` : `word-${lemma}`,
  acceptedForms: [lemma],
  gloss: lemma,
  definition: `definition of ${lemma}`,
  frames: [{ frame: lemma, gappedFrame: '____' }],
})

const lessonOf = (id: string, lemmas: ReadonlyArray<string>): Lesson => ({
  ...lessonOne,
  id,
  words: lemmas.map(wordOf),
})

const firstLesson = lessonOf('lesson-17', ['say', 'make', 'know', 'time', 'year'])

const secondLesson = lessonOf('lesson-18', ['think', 'see', 'come', 'want', 'look'])

const unstudiedLesson = lessonOf('lesson-19', ['use', 'find', 'give', 'tell', 'take'])

const unitLesson = lessonOf('unit-lesson-1', ['look up', 'make up', 'want in'])

const bandWords = [...firstLesson.words, ...secondLesson.words, ...unstudiedLesson.words].map(
  ({ acceptedForms }) => ({ headword: acceptedForms[0], isChrome: false }),
)

const heldOutWords = ['want', 'make', 'give', 'see', 'know', 'come', 'time']

const studiedCards: ReadonlyArray<HeldCard> = [
  'word-say',
  'word-year',
  'word-think',
  'word-look',
  'unit-look-up',
].map((wordId) => ({ wordId, card: MemoryCard.entered(weeksAfterStart(1)) }))

const skippedRelease: HoldoutCheck = { kind: 'skipped', week: 24, skippedAt: weeksAfterStart(24) }

const takenRelease: HoldoutCheck = {
  kind: 'taken',
  week: 24,
  begunAt: weeksAfterStart(24),
  sample: { wordIds: [], heldOutWordIds: [] },
  heldOutScore: 0,
  practisedScore: 0,
  takenAt: weeksAfterStart(24),
}

const releasedWordsOf = (
  checks: ReadonlyArray<HoldoutCheck>,
): ReadonlyArray<readonly [string, ReadonlyArray<string>]> =>
  releasedLessonsOf([{ band: 1, startedAt: bandStartedAt, heldOutWords, checks }], studiedCards, {
    lessons: inMemoryLessons([firstLesson, secondLesson, unstudiedLesson, unitLesson], []),
    bands: inMemoryBands([
      { band: 1, lessonIds: ['lesson-17', 'lesson-18', 'lesson-19'], words: bandWords },
    ]),
  }).map(({ id, words }) => [id, words.map(({ id: wordId }) => wordId)])

describe('the release of the held-out words', () => {
  it.each([
    ['skipped', skippedRelease],
    ['taken', takenRelease],
  ])('releases the held-out words after the 24-week check, %s', (_, release) => {
    expect(releasedWordsOf([release])[0]).toEqual([
      'released-1-1',
      ['word-make', 'unit-make-up', 'word-know', 'word-time', 'word-see', 'word-come'],
    ])
  })

  it('holds the held-out words back until the 24-week check is taken or skipped', () => {
    expect(releasedWordsOf([])).toEqual([])
  })

  it('releases the words of studied lessons as lessons of 5 in rank order', () => {
    expect(releasedWordsOf([skippedRelease])[1]).toEqual([
      'released-1-2',
      ['word-want', 'unit-want-in'],
    ])
  })

  it('releases no word of a lesson unstudied at the release', () => {
    expect(releasedWordsOf([skippedRelease]).flatMap(([, words]) => words)).not.toContain(
      'word-give',
    )
  })
})

describe('releasedLessonsOf', () => {
  const startOf = (
    band: Band,
    held: ReadonlyArray<string>,
    checks: ReadonlyArray<HoldoutCheck>,
  ): BandStart => ({ band, startedAt: bandStartedAt, heldOutWords: held, checks })

  const releasedAt = (weeks: number): HoldoutCheck => ({
    kind: 'skipped',
    week: 24,
    skippedAt: weeksAfterStart(weeks),
  })

  const phrasal = lessonOf('unit-lesson-2', ['say so', 'look up'])

  const content = {
    lessons: inMemoryLessons([firstLesson, phrasal], []),
    bands: inMemoryBands([
      { band: 1, lessonIds: ['lesson-17'], words: bandWords },
      { band: 2, lessonIds: [], words: [{ headword: 'so', isChrome: false }] },
    ]),
  }

  const cards = ['word-make', 'unit-look-up'].map((wordId) => ({
    wordId,
    card: MemoryCard.entered(weeksAfterStart(1)),
  }))

  const releasedIdsOf = (starts: ReadonlyArray<BandStart>) =>
    releasedLessonsOf(starts, cards, content).map(({ id, band, position, words }) => ({
      id,
      band,
      position,
      words: words.map(({ id: wordId }) => wordId),
    }))

  it('holds a unit back while another band holding one of its words is not released', () => {
    const starts = [startOf(1, ['say'], [releasedAt(24)]), startOf(2, ['so'], [])]

    expect(releasedIdsOf(starts)).toEqual([
      { id: 'released-1-1', band: 1, position: 1, words: ['word-say'] },
    ])
  })

  it('releases a unit with the band whose words are released last', () => {
    const starts = [startOf(1, ['say'], [releasedAt(24)]), startOf(2, ['so'], [releasedAt(30)])]

    expect(releasedIdsOf(starts)).toEqual([
      { id: 'released-1-1', band: 1, position: 1, words: ['word-say'] },
      { id: 'released-2-1', band: 2, position: 1, words: ['unit-say-so'] },
    ])
  })

  it('takes the longest duration and the highest school level of its words’ lessons', () => {
    const slowLesson = { ...phrasal, durationSeconds: 900, requiredSchoolLevel: 3 }
    const [released] = releasedLessonsOf([startOf(1, ['say'], [releasedAt(24)])], cards, {
      ...content,
      lessons: inMemoryLessons([firstLesson, slowLesson], []),
    })

    expect([released?.durationSeconds, released?.requiredSchoolLevel]).toEqual([900, 3])
  })
})

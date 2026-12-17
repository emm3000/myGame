import { assert, describe, expect, it } from 'vitest'
import type { ShelvedLesson } from '#content/domain/LessonLibrary'
import { defaultMemoryTerms } from '#memory/domain/MemoryTerms'
import { Instant } from '#time/Instant'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import { unitLessonOne } from '../../curriculum/testing/unitLessonOne'
import type { Lesson, LessonWord } from '../../domain/Lesson'
import type { FrameToken } from '../../frames/domain/FrameToken'
import { inMemoryFrames } from '../../frames/testing/inMemoryFrames'
import type { Scaffold } from '../../scaffold/domain/Scaffold'
import { cardReviewedAtEachDue } from '../testing/cardReviewedAtEachDue'
import type { CardWithReviews } from './CardWithReviews'
import type { LearnerWord, LearnerWords } from './LearnerWords'
import { type LearnerWordsLibrary, learnerWordsOf } from './learnerWordsOf'

const instantOf = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const firstDay = instantOf('2026-12-16T09:00:00Z')

const shelved = (lesson: Lesson): ShelvedLesson => ({
  ...lesson,
  theme: 'Around town',
  topic: 'dayToDay',
})

const frameTokensOf = (word: LessonWord, frame: string): ReadonlyArray<FrameToken> => {
  const [lemma] = word.acceptedForms
  return frame
    .split(new RegExp(`\\b(${lemma.split(' ').join('|')})\\b`, 'i'))
    .filter((text) => text !== '')
    .map((text) => ({
      text,
      wordId: lemma.split(' ').includes(text.toLowerCase()) ? word.id : null,
    }))
}

const libraryOf = (lessons: ReadonlyArray<Lesson>): LearnerWordsLibrary => ({
  ...inMemoryFrames(
    lessons.flatMap(({ words }) =>
      words.flatMap((word) =>
        word.frames.map(({ frame }) => ({
          wordId: word.id,
          frame,
          tokens: frameTokensOf(word, frame),
        })),
      ),
    ),
    new Map(),
  ),
  lessons: () => lessons.map(shelved),
  keptSecondsBeforeDue: () => 28_800,
  wordsToWorkOnTerms: () => ({ misses: 2, lastReviews: 6, wordsPerRead: 10 }),
})

const readWords = (
  cards: ReadonlyArray<CardWithReviews>,
  readAt: string,
  {
    scaffold = 'es',
    lessons = [lessonOne],
  }: { readonly scaffold?: Scaffold; readonly lessons?: ReadonlyArray<Lesson> } = {},
): LearnerWords => {
  const read = learnerWordsOf(
    { scaffold, cards },
    libraryOf(lessons),
    instantOf(readAt),
    defaultMemoryTerms,
  )
  assert(read.ok)
  return read.value
}

const learnedWord = (wordId: string, enteredAt: string): CardWithReviews =>
  cardReviewedAtEachDue(wordId, instantOf(enteredAt), ['good', 'good', 'good', 'good'])

const wordIdsOf = (words: ReadonlyArray<{ readonly wordId: string }>): ReadonlyArray<string> =>
  words.map(({ wordId }) => wordId)

const markedSentenceOf = ({ sentence }: LearnerWord): string =>
  sentence.map(({ text, isReadWord }) => (isReadWord ? `[${text}]` : text)).join('')

describe('learnerWordsOf', () => {
  const hardWord = cardReviewedAtEachDue('school', firstDay, [
    'good',
    'good',
    'again',
    'good',
    'again',
    'good',
  ])

  it('lists the hard word as a word and as one to work on 8 hours and a half before its review', () => {
    const { words, toWorkOn, toWorkOnKeptCount } = readWords([hardWord], '2026-12-20T01:00:00Z')

    expect({ wordIds: wordIdsOf(words), toWorkOn, toWorkOnKeptCount }).toEqual({
      wordIds: ['school'],
      toWorkOn: [{ wordId: 'school', missed: 2, of: 6 }],
      toWorkOnKeptCount: 0,
    })
  })

  it('keeps the hard word 7 hours and a half before its review, in neither list and counted', () => {
    const { words, toWorkOn, toWorkOnKeptCount } = readWords([hardWord], '2026-12-20T02:00:00Z')

    expect({ wordIds: wordIdsOf(words), toWorkOn, toWorkOnKeptCount }).toEqual({
      wordIds: [],
      toWorkOn: [],
      toWorkOnKeptCount: 1,
    })
  })

  it('shows a word in its anchor frame with the word marked, though a later frame is open', () => {
    const [home, ...otherWords] = lessonOne.words
    assert(home !== undefined)
    const homeWithALaterFrame: LessonWord = {
      ...home,
      frames: [
        home.frames[0],
        { frame: 'My home is new.', gappedFrame: 'My ____ is new.', fromLessonId: 'lesson-1' },
      ],
    }
    const studiedLesson = { ...lessonOne, words: [homeWithALaterFrame, ...otherWords] }
    const cards = studiedLesson.words.map(({ id }) =>
      cardReviewedAtEachDue(id, firstDay, ['again']),
    )

    const { words } = readWords(cards, '2026-12-16T09:00:30Z', { lessons: [studiedLesson] })

    expect(words.slice(0, 1).map(markedSentenceOf)).toEqual(['We have a new [home] in this town.'])
  })

  it('answers each word that holds a card in the order of the curriculum, with its standing and its meaning', () => {
    const cards = [
      cardReviewedAtEachDue('work', firstDay, ['good', 'good']),
      cardReviewedAtEachDue('school', firstDay, ['good', 'good', 'good']),
      cardReviewedAtEachDue('home', firstDay, []),
    ]

    const { words } = readWords(cards, '2026-12-17T09:00:00Z')

    expect(
      words.map(({ wordId, standing, word, meaning }) => ({ wordId, standing, word, meaning })),
    ).toEqual([
      { wordId: 'home', standing: 'recognize', word: 'home', meaning: 'hogar' },
      { wordId: 'school', standing: 'hold', word: 'school', meaning: 'escuela' },
      { wordId: 'work', standing: 'recall', word: 'work', meaning: 'trabajar' },
    ])
  })

  it('gives a word its definition as its meaning when the learner has no scaffold', () => {
    const { words } = readWords([hardWord], '2026-12-20T01:00:00Z', { scaffold: 'none' })

    expect(words.map(({ meaning }) => meaning)).toEqual(['a place where children learn'])
  })

  it('marks each word of a unit', () => {
    const giveUp = cardReviewedAtEachDue('give-up', firstDay, ['good', 'good'])

    const { words } = readWords([giveUp], '2026-12-17T09:00:00Z', { lessons: [unitLessonOne] })

    expect(words.map(markedSentenceOf)).toEqual(['She will not [give] [up].'])
  })

  it('counts the kept words of each standing past the first reviews, and no word shown', () => {
    const cards = [
      cardReviewedAtEachDue('home', firstDay, ['good']),
      cardReviewedAtEachDue('school', firstDay, ['good', 'good']),
      cardReviewedAtEachDue('work', firstDay, ['good', 'good', 'good']),
      cardReviewedAtEachDue('money', firstDay, ['good', 'good', 'good', 'good']),
      cardReviewedAtEachDue('food', instantOf('2027-02-20T09:00:00Z'), ['good', 'good', 'good']),
    ]

    const { words, keptCounts } = readWords(cards, '2027-03-01T09:00:00Z')

    expect({ wordIds: wordIdsOf(words), keptCounts }).toEqual({
      wordIds: ['food'],
      keptCounts: { recall: 1, hold: 1, retained: 1 },
    })
  })

  it('names the words learned, and no word that is still to be proved', () => {
    const cards = [
      learnedWord('school', '2027-01-20T09:00:00Z'),
      cardReviewedAtEachDue('work', instantOf('2027-01-20T09:00:00Z'), ['good', 'good', 'good']),
    ]

    expect(readWords(cards, '2027-02-03T09:00:00Z').learnedLast).toEqual(['school'])
  })

  it('leaves a word kept for its review out of the words learned last', () => {
    const cards = [
      learnedWord('food', '2026-12-16T09:00:00Z'),
      learnedWord('school', '2027-01-20T09:00:00Z'),
    ]

    expect(readWords(cards, '2027-02-13T08:00:00Z').learnedLast).toEqual(['school'])
  })

  it('names at most two words learned last, the latest proved first', () => {
    const cards = [
      learnedWord('home', '2026-12-16T09:00:00Z'),
      learnedWord('school', '2026-12-18T09:00:00Z'),
      learnedWord('work', '2026-12-17T09:00:00Z'),
    ]

    expect(readWords(cards, '2027-01-10T09:00:00Z').learnedLast).toEqual(['school', 'work'])
  })

  it('names words proved at the same instant by their id', () => {
    const cards = ['home', 'school', 'work', 'money', 'food'].map((wordId) =>
      learnedWord(wordId, '2026-12-16T09:00:00Z'),
    )

    expect(readWords(cards, '2027-01-10T09:00:00Z').learnedLast).toEqual(['food', 'home'])
  })
})

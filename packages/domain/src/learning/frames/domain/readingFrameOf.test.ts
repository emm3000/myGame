import { assert, describe, expect, it } from 'vitest'
import { inMemoryBands } from '../../curriculum/testing/inMemoryBands'
import { inMemoryLessons } from '../../curriculum/testing/inMemoryLessons'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import { townLessonTwo } from '../../curriculum/testing/townLessonTwo'
import { unitLessonOne } from '../../curriculum/testing/unitLessonOne'
import type { LessonWord } from '../../domain/Lesson'
import { inMemoryFrames, type ResolvedFrame } from '../testing/inMemoryFrames'
import type { FrameLearner } from './FrameLearner'
import { readingFrameOf } from './readingFrameOf'

const home = lessonOne.words[0]
assert(home !== undefined)

const homeInItsAnchor: ResolvedFrame = {
  wordId: 'home',
  frame: 'We have a new home in this town.',
  tokens: [
    { text: 'We have a new ', wordId: null },
    { text: 'home', wordId: 'home' },
    { text: ' in this ', wordId: null },
    { text: 'town', wordId: 'town' },
    { text: '.', wordId: null },
  ],
}

const findOut = unitLessonOne.words[1]
assert(findOut !== undefined)

const findOutInItsAnchor: ResolvedFrame = {
  wordId: 'find-out',
  frame: 'We will find out today.',
  tokens: [
    { text: 'We will ', wordId: null },
    { text: 'find', wordId: 'find-out' },
    { text: ' ', wordId: null },
    { text: 'out', wordId: 'find-out' },
    { text: ' today.', wordId: null },
  ],
}

const reader: FrameLearner = {
  cards: new Map(),
  placedOutBands: [],
  scaffold: 'es',
  lessons: {
    ...inMemoryLessons([lessonOne, townLessonTwo, unitLessonOne], []),
    ...inMemoryBands([]),
    ...inMemoryFrames([homeInItsAnchor, findOutInItsAnchor], new Map()),
  },
}

const marksOf = (word: LessonWord): ReadonlyArray<unknown> =>
  readingFrameOf(word, reader).map(({ text, isReadWord }) => ({ text, isReadWord }))

describe('readingFrameOf', () => {
  it("reads a word's anchor frame with its card words supported, never the read word", () => {
    const supports = readingFrameOf(home, reader).map(({ text, support }) => ({ text, support }))

    expect(supports).toEqual([
      { text: 'We have a new ', support: null },
      { text: 'home', support: null },
      { text: ' in this ', support: null },
      { text: 'town', support: { shown: 'beside', text: 'pueblo', language: 'es' } },
      { text: '.', support: null },
    ])
  })

  it("a lesson's reading marks the tokens of its own word and no other", () => {
    expect(marksOf(home)).toEqual([
      { text: 'We have a new ', isReadWord: false },
      { text: 'home', isReadWord: true },
      { text: ' in this ', isReadWord: false },
      { text: 'town', isReadWord: false },
      { text: '.', isReadWord: false },
    ])
  })

  it("a unit's reading marks each of its words", () => {
    expect(marksOf(findOut)).toEqual([
      { text: 'We will ', isReadWord: false },
      { text: 'find', isReadWord: true },
      { text: ' ', isReadWord: false },
      { text: 'out', isReadWord: true },
      { text: ' today.', isReadWord: false },
    ])
  })

  it('a marked token carries no support', () => {
    const marked = [home, findOut]
      .flatMap((word) => readingFrameOf(word, reader))
      .filter(({ isReadWord }) => isReadWord)

    expect(marked.map(({ text, support }) => ({ text, support }))).toEqual([
      { text: 'home', support: null },
      { text: 'find', support: null },
      { text: 'out', support: null },
    ])
  })
})

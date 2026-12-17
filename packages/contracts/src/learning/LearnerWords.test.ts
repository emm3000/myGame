import { describe, expect, it } from 'vitest'
import { LearnerWordsSchema } from '../index'

const schoolInItsSentence = {
  wordId: 'lesson-1-2',
  standing: 'recall',
  word: 'school',
  meaning: 'escuela',
  sentence: [
    { text: 'I walk to ', isReadWord: false },
    { text: 'school', isReadWord: true },
    { text: ' every day.', isReadWord: false },
  ],
}

const learnerWords = {
  words: [schoolInItsSentence],
  toWorkOn: [{ wordId: 'lesson-1-2', missed: 2, of: 6 }],
  toWorkOnKeptCount: 1,
  learnedLast: [],
  keptCounts: { recall: 1, hold: 0, retained: 2 },
}

describe('LearnerWordsSchema', () => {
  it('reads the words, the ones to work on, the ones learned last and the kept counts', () => {
    expect(LearnerWordsSchema.parse(learnerWords)).toEqual(learnerWords)
  })

  it('rejects a word without a sentence', () => {
    const words = [{ ...schoolInItsSentence, sentence: [] }]

    expect(LearnerWordsSchema.safeParse({ ...learnerWords, words }).success).toBe(false)
  })

  it('rejects a sentence whose spans carry a support', () => {
    const sentence = [{ text: 'school', isReadWord: true, support: null }]
    const words = [{ ...schoolInItsSentence, sentence }]

    expect(LearnerWordsSchema.safeParse({ ...learnerWords, words }).success).toBe(false)
  })

  it('rejects kept counts that miss a standing', () => {
    const keptCounts = { recall: 1, hold: 0 }

    expect(LearnerWordsSchema.safeParse({ ...learnerWords, keptCounts }).success).toBe(false)
  })
})

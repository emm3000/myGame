import { describe, expect, it } from 'vitest'
import { LessonReadingSchema } from '../index'

const readableHome = {
  wordId: 'lesson-1-1',
  word: 'home',
  support: { shown: 'beside', text: 'hogar', language: 'es' },
  frame: [
    { text: 'This is my ', support: null, isReadWord: false },
    { text: 'home', support: null, isReadWord: true },
    { text: '.', support: null, isReadWord: false },
  ],
}

describe('LessonReadingSchema', () => {
  it('reads each word with its support and its frame, and the count kept for review', () => {
    const reading = { lessonId: 'lesson-1', words: [readableHome], keptCount: 4 }

    expect(LessonReadingSchema.parse(reading)).toEqual(reading)
  })

  it('reads a lesson whose every word is kept for its review', () => {
    const reading = { lessonId: 'lesson-1', words: [], keptCount: 5 }

    expect(LessonReadingSchema.parse(reading)).toEqual(reading)
  })

  it('rejects a word without a frame', () => {
    const reading = { lessonId: 'lesson-1', words: [{ ...readableHome, frame: [] }], keptCount: 4 }

    expect(LessonReadingSchema.safeParse(reading).success).toBe(false)
  })
})

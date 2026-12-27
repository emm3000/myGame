import { describe, expect, it } from 'vitest'
import { CurriculumContentSchema } from '../index'

const curriculum = {
  chromeLessonCount: 1,
  lessonIds: ['lesson-1'],
  keepGoing: { wordsPerRead: 10, secondsBeforeDue: 86_400 },
  keptSecondsBeforeDue: 28_800,
  wordsToWorkOn: { misses: 2, lastReviews: 6, wordsPerRead: 10 },
  feedbackBudget: { requestsPerPlayer: 20, requestsPerGame: 30 },
  callBudget: { callsPerPlayer: 4, callsPerGame: 6 },
}

describe('CurriculumContentSchema', () => {
  it('parses the lessons in order with the chrome count and the Keep going terms', () => {
    expect(CurriculumContentSchema.parse(curriculum)).toEqual(curriculum)
  })

  it('rejects a curriculum that still names a skill', () => {
    const skill = { resource: 'money', ratePercent: 5 }

    expect(CurriculumContentSchema.safeParse({ ...curriculum, skill }).success).toBe(false)
  })

  it('rejects a curriculum of no lesson', () => {
    expect(CurriculumContentSchema.safeParse({ ...curriculum, lessonIds: [] }).success).toBe(false)
  })

  it('rejects a Keep going read of no word', () => {
    const keepGoing = { wordsPerRead: 0, secondsBeforeDue: 86_400 }

    expect(CurriculumContentSchema.safeParse({ ...curriculum, keepGoing }).success).toBe(false)
  })

  it('rejects a curriculum that does not say how long a word is kept for its review', () => {
    const { keptSecondsBeforeDue: _, ...withoutKeptSeconds } = curriculum

    expect(CurriculumContentSchema.safeParse(withoutKeptSeconds).success).toBe(false)
  })

  it('rejects a curriculum that does not say which words are to work on', () => {
    const { wordsToWorkOn: _, ...withoutWordsToWorkOn } = curriculum

    expect(CurriculumContentSchema.safeParse(withoutWordsToWorkOn).success).toBe(false)
  })

  it.each(['misses', 'lastReviews', 'wordsPerRead'])(
    'rejects words to work on of no %s',
    (term) => {
      const wordsToWorkOn = { ...curriculum.wordsToWorkOn, [term]: 0 }

      expect(CurriculumContentSchema.safeParse({ ...curriculum, wordsToWorkOn }).success).toBe(
        false,
      )
    },
  )

  it('refuses a curriculum whose misses exceed its last reviews', () => {
    const wordsToWorkOn = { ...curriculum.wordsToWorkOn, misses: 7, lastReviews: 6 }

    expect(CurriculumContentSchema.safeParse({ ...curriculum, wordsToWorkOn }).success).toBe(false)
  })

  it('parses a curriculum whose misses equal its last reviews', () => {
    const wordsToWorkOn = { ...curriculum.wordsToWorkOn, misses: 6, lastReviews: 6 }

    expect(CurriculumContentSchema.safeParse({ ...curriculum, wordsToWorkOn }).success).toBe(true)
  })

  it.each(['callsPerPlayer', 'callsPerGame'])('rejects a call budget of no %s', (term) => {
    const callBudget = { ...curriculum.callBudget, [term]: 0 }

    expect(CurriculumContentSchema.safeParse({ ...curriculum, callBudget }).success).toBe(false)
  })

  it('rejects a curriculum that does not say how many calls a day admits', () => {
    const { callBudget: _, ...withoutCallBudget } = curriculum

    expect(CurriculumContentSchema.safeParse(withoutCallBudget).success).toBe(false)
  })

  it('rejects a key the curriculum does not know', () => {
    expect(CurriculumContentSchema.safeParse({ ...curriculum, bands: 3 }).success).toBe(false)
  })
})

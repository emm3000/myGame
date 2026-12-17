import { describe, expect, it } from 'vitest'
import { LearnerNextStepSchema } from '../index'

describe('LearnerNextStepSchema', () => {
  it('reads a lesson to study with the text to read beside it', () => {
    const step = {
      kind: 'lessonToStudy',
      lessonId: 'lesson-2',
      text: { id: 'text-1', title: 'A New Course', fromLessonId: 'lesson-31' },
    }

    expect(LearnerNextStepSchema.parse(step)).toEqual(step)
  })

  it('reads the reviews with the lesson that would be next', () => {
    const step = {
      kind: 'reviews',
      count: 2,
      formats: { recognition: 0, recall: 1, sentence: 1 },
      readFirst: [],
      lessonId: 'lesson-2',
    }

    expect(LearnerNextStepSchema.parse(step)).toEqual(step)
  })

  it('reads the reviews with no lesson left to study', () => {
    const step = {
      kind: 'reviews',
      count: 2,
      formats: { recognition: 0, recall: 1, sentence: 1 },
      readFirst: [],
      lessonId: null,
    }

    expect(LearnerNextStepSchema.parse(step)).toEqual(step)
  })

  it('rejects the reviews that do not say which lesson would be next', () => {
    const step = {
      kind: 'reviews',
      count: 2,
      formats: { recognition: 0, recall: 1, sentence: 1 },
      readFirst: [],
    }

    expect(LearnerNextStepSchema.safeParse(step).success).toBe(false)
  })

  it('rejects the reviews that leave out a format', () => {
    const step = {
      kind: 'reviews',
      count: 2,
      formats: { recognition: 0, recall: 2 },
      readFirst: [],
      lessonId: null,
    }

    expect(LearnerNextStepSchema.safeParse(step).error?.issues.map(({ path }) => path)).toEqual([
      ['formats', 'sentence'],
    ])
  })

  it('rejects a caught-up step for the learning cap', () => {
    expect(
      LearnerNextStepSchema.safeParse({ kind: 'caughtUp', reason: 'learningCap', text: null })
        .success,
    ).toBe(false)
  })
})

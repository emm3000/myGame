import { describe, expect, it } from 'vitest'
import { LearnerNextStepSchema } from '../index'

describe('LearnerNextStepSchema', () => {
  it('reads a lesson to study with the text to read beside it', () => {
    const step = {
      kind: 'lessonToStudy',
      lessonId: 'lesson-2',
      text: { id: 'text-1', title: 'A New Course' },
    }

    expect(LearnerNextStepSchema.parse(step)).toEqual(step)
  })

  it('rejects a caught-up step for the learning cap', () => {
    expect(
      LearnerNextStepSchema.safeParse({ kind: 'caughtUp', reason: 'learningCap', text: null })
        .success,
    ).toBe(false)
  })
})

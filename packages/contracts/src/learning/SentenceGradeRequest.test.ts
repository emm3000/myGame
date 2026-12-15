import { describe, expect, it } from 'vitest'
import { SentenceGradeRequestSchema } from '../index'

describe('SentenceGradeRequestSchema', () => {
  it('parses the two grades a learner gives', () => {
    const grades = [{ grade: 'close' }, { grade: 'missed' }]

    expect(grades.map((grade) => SentenceGradeRequestSchema.safeParse(grade).success)).toEqual([
      true,
      true,
    ])
  })

  it('rejects a grade that names a rating', () => {
    expect(SentenceGradeRequestSchema.safeParse({ grade: 'good' }).success).toBe(false)
  })

  it('rejects a grade that sends the sentence again', () => {
    expect(
      SentenceGradeRequestSchema.safeParse({ grade: 'close', answer: 'I walk school.' }).success,
    ).toBe(false)
  })
})

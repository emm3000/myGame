import { describe, expect, it } from 'vitest'
import { ReadLessonRequestSchema } from '../index'

describe('ReadLessonRequestSchema', () => {
  it('parses the lesson the path names', () => {
    expect(ReadLessonRequestSchema.parse({ lessonId: 'lesson-1' })).toEqual({
      lessonId: 'lesson-1',
    })
  })

  it('rejects an empty lesson id', () => {
    expect(ReadLessonRequestSchema.safeParse({ lessonId: '' }).success).toBe(false)
  })
})

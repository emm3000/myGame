import { expect, it } from 'vitest'
import { chromeLessonIdsOf } from './chromeLessonIdsOf'
import { recordContent } from './recordSittings'

it('keeps the ids of a chrome lesson and of its words, and nothing else', () => {
  expect(chromeLessonIdsOf(recordContent)).toEqual([{ id: 'lesson-1', wordIds: ['lesson-1-1'] }])
})

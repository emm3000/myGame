import { describe, expect, it } from 'vitest'
import { StoryContentSchema } from '../index'

const findOut = {
  wordId: 'word-128',
  forms: ['find out', 'found out'],
  allowsWordsBetween: true,
}

const story = { id: 'the-demo-moved', firstLine: 'What happened?', units: [findOut] }

describe('StoryContentSchema', () => {
  it('parses a story with its first line and its units', () => {
    expect(StoryContentSchema.parse(story)).toEqual(story)
  })

  it('rejects a unit with no form', () => {
    const formless = { ...story, units: [{ ...findOut, forms: [] }] }

    expect(StoryContentSchema.safeParse(formless).success).toBe(false)
  })

  it('rejects a unit that does not say whether words may stand between', () => {
    const { allowsWordsBetween: _, ...silent } = findOut

    expect(StoryContentSchema.safeParse({ ...story, units: [silent] }).success).toBe(false)
  })
})

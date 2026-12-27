import { describe, expect, it } from 'vitest'
import { SentenceFeedbackSchema } from '../index'

describe('SentenceFeedbackSchema', () => {
  it('parses a natural answer, which carries no correction', () => {
    expect(SentenceFeedbackSchema.parse({ kind: 'natural' })).toEqual({ kind: 'natural' })
  })

  it('parses a corrected answer with no correction', () => {
    expect(SentenceFeedbackSchema.parse({ kind: 'corrected' })).toEqual({ kind: 'corrected' })
  })

  it('rejects a corrected answer that carries a correction', () => {
    expect(
      SentenceFeedbackSchema.safeParse({ kind: 'corrected', correction: 'I go home.' }).success,
    ).toBe(false)
  })

  it('rejects an unclear answer that carries a correction', () => {
    expect(
      SentenceFeedbackSchema.safeParse({ kind: 'unclear', correction: 'I go home.' }).success,
    ).toBe(false)
  })
})

import { describe, expect, it } from 'vitest'
import { SentenceFeedbackRequestSchema } from '../index'

describe('SentenceFeedbackRequestSchema', () => {
  it('parses the word and the sentence the player wrote', () => {
    const request = { wordId: 'home', sentence: 'I go home.' }

    expect(SentenceFeedbackRequestSchema.parse(request)).toEqual(request)
  })

  it('leaves a blank sentence to the use case, which refuses it in its order', () => {
    expect(SentenceFeedbackRequestSchema.safeParse({ wordId: 'home', sentence: ' ' }).success).toBe(
      true,
    )
  })

  it('rejects a request with no word', () => {
    expect(SentenceFeedbackRequestSchema.safeParse({ wordId: '', sentence: 'Hi.' }).success).toBe(
      false,
    )
  })
})

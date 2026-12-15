import { describe, expect, it } from 'vitest'
import { comparedTokensOf } from './comparedTokensOf'

describe('comparedTokensOf', () => {
  it('compares a sentence as its words in lower case, its final mark dropped', () => {
    expect(comparedTokensOf('When do you go home?')).toEqual(['when', 'do', 'you', 'go', 'home'])
  })

  it('keeps an apostrophe as a token where it drops a comma', () => {
    expect(comparedTokensOf("Keep it, I don't need it.")).toEqual([
      'keep',
      'it',
      'i',
      'don',
      "'",
      't',
      'need',
      'it',
    ])
  })
})

import { describe, expect, it } from 'vitest'
import { refusalNotEnoughWords } from './generated/en'

describe('the English refusal for too few stable words', () => {
  it('reads them as words out of learning on the web and the api', () => {
    expect(refusalNotEnoughWords({ needed: 10, held: 9, standing: 'stable' })).toBe(
      'This level needs 10 words out of learning and you have 9. Study new lessons and review the words that are due.',
    )
  })
})

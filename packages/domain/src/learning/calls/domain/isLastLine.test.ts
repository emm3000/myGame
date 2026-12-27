import { describe, expect, it } from 'vitest'
import { isLastLine } from './isLastLine'

describe('isLastLine', () => {
  it('ends a call at the line after the sixth reply', () => {
    expect([5, 6].map((replyCount) => isLastLine(replyCount, false))).toEqual([false, true])
  })

  it('ends a call from the third reply on at the first line by which every phrase was said', () => {
    expect([1, 2, 3, 4].map((replyCount) => isLastLine(replyCount, true))).toEqual([
      false,
      false,
      true,
      true,
    ])
  })

  it('goes on after the third reply while a phrase is unsaid', () => {
    expect(isLastLine(3, false)).toBe(false)
  })
})

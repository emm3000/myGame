import { describe, expect, it } from 'vitest'
import { isSameSentence, sentenceComparisonOf } from './sentenceComparisonOf'

describe('isSameSentence', () => {
  it('reads a sentence typed with no capital or final mark as the same', () => {
    expect(isSameSentence('When do you go home?', 'when do you go home')).toBe(true)
  })

  it('reads a sentence that lacks a word of the frame as another sentence', () => {
    expect(isSameSentence('When do you go home?', 'When you go home?')).toBe(false)
  })

  it('reads a sentence typed with no comma and a typographic apostrophe as the same', () => {
    expect(isSameSentence("Keep it, I don't need it.", 'keep it i don’t need it')).toBe(true)
  })

  it('reads a sentence that drops an apostrophe as another sentence', () => {
    expect(isSameSentence("Keep it, I don't need it.", 'Keep it, I dont need it.')).toBe(false)
  })
})

const missedWordsOf = (frame: string, typed: string): ReadonlyArray<string> =>
  sentenceComparisonOf(frame, typed)
    .frame.filter(({ isMissed }) => isMissed)
    .map(({ text }) => text)

const extraWordsOf = (frame: string, typed: string): ReadonlyArray<string> =>
  sentenceComparisonOf(frame, typed)
    .typed.filter(({ isExtra }) => isExtra)
    .map(({ text }) => text)

describe('sentenceComparisonOf', () => {
  it('marks a word of the frame the typed sentence lacks as missed', () => {
    expect(missedWordsOf('When do you go home?', 'When you go home?')).toEqual(['do'])
  })

  it('marks a typed word the frame lacks as extra', () => {
    expect(extraWordsOf('When do you go home?', 'When do you go to home?')).toEqual(['to'])
  })

  it('marks a word typed for another on both sides', () => {
    expect(sentenceComparisonOf('You go home?', 'you go house')).toEqual({
      frame: [
        { text: 'You', isMissed: false },
        { text: ' ', isMissed: false },
        { text: 'go', isMissed: false },
        { text: ' ', isMissed: false },
        { text: 'home', isMissed: true },
        { text: '?', isMissed: false },
      ],
      typed: [
        { text: 'you', isExtra: false },
        { text: ' ', isExtra: false },
        { text: 'go', isExtra: false },
        { text: ' ', isExtra: false },
        { text: 'house', isExtra: true },
      ],
    })
  })

  it('marks a written word when only some of its tokens are missed', () => {
    expect(missedWordsOf("Keep it, I don't need it.", 'Keep it, I don need it.')).toEqual(["don't"])
  })

  it('leaves the comma after a missed word out of its mark', () => {
    expect(missedWordsOf('Keep it, I know.', 'Keep, I know.')).toEqual(['it'])
  })

  it('keeps the later word of the frame where two subsequences are as long', () => {
    expect(missedWordsOf('Do you go home?', 'You do go home?')).toEqual(['Do'])
  })

  it('marks as extra the typed word the kept subsequence leaves out', () => {
    expect(extraWordsOf('Do you go home?', 'You do go home?')).toEqual(['do'])
  })

  it('marks every word of the frame as missed when nothing is typed', () => {
    expect(missedWordsOf('Go home.', '')).toEqual(['Go', 'home'])
  })

  it.each([
    ["Keep it, I don't need it.", 'keep  it… i don’t “need” it \n'],
    ['When do you go home?', ' — ¿cuándo go café 👩‍🚀 home?! '],
    ['Go home.', ''],
  ])('cuts spans that join back into %j as written and %j as typed', (frame, typed) => {
    const comparison = sentenceComparisonOf(frame, typed)

    expect([
      comparison.frame.map(({ text }) => text).join(''),
      comparison.typed.map(({ text }) => text).join(''),
    ]).toEqual([frame, typed])
  })
})

import { describe, expect, it } from 'vitest'
import { isUnitSaid } from './isUnitSaid'
import type { StoryUnit } from './Story'

const workOut: StoryUnit = {
  wordId: 'word-302',
  forms: ['work out', 'works out', 'worked out', 'working out'],
  allowsWordsBetween: true,
}

const runOut: StoryUnit = {
  wordId: 'word-435',
  forms: ['run out', 'runs out', 'ran out', 'running out'],
  allowsWordsBetween: false,
}

const bringUp: StoryUnit = {
  wordId: 'word-344',
  forms: ['bring up', 'brings up', 'brought up', 'bringing up'],
  allowsWordsBetween: true,
}

describe('isUnitSaid', () => {
  it("says a phrase when a form's words come in order, side by side", () => {
    expect(isUnitSaid(runOut, 'We RAN out of time.')).toBe(true)
  })

  it('says no phrase whose words come in another order', () => {
    expect(isUnitSaid(runOut, 'Out we ran.')).toBe(false)
  })

  it('says no phrase on a word that only holds its letters', () => {
    expect(isUnitSaid(runOut, 'We ran outside.')).toBe(false)
  })

  it('says a phrase with one to three words between where the file allows it', () => {
    expect([
      isUnitSaid(workOut, "We'll work it out."),
      isUnitSaid(bringUp, "Don't bring the new bug up."),
    ]).toEqual([true, true])
  })

  it('says a phrase whatever its sense', () => {
    expect(isUnitSaid(bringUp, 'We need to bring everything up to date.')).toBe(true)
  })

  it('says no phrase with words between where the file allows none', () => {
    expect(isUnitSaid(runOut, 'We can run it out.')).toBe(false)
  })

  it('says no phrase with four words between', () => {
    expect(isUnitSaid(bringUp, "Don't bring the big new bug up.")).toBe(false)
  })

  it('says no phrase with punctuation between', () => {
    expect(isUnitSaid(workOut, 'I work, so get out.')).toBe(false)
  })

  it('counts a word with an apostrophe between as one word, never as punctuation', () => {
    expect([
      isUnitSaid(bringUp, "Don't bring the client's bug up."),
      isUnitSaid(bringUp, 'Don’t bring the client’s new bug up.'),
    ]).toEqual([true, false])
  })
})

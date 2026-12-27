import {
  callPhrasesOf,
  defaultMemoryTerms,
  type HeldCard,
  Instant,
  type LessonId,
  MemoryCard,
} from '@mygame/domain'
import { assert, describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { readJsonLessonLibrary } from './readJsonLessonLibrary'
import { readStoryFile } from './readStoryFile'

const shippedContent = apiPackagePath('content/')

const story = readStoryFile(shippedContent)
const library = readJsonLessonLibrary(shippedContent)
const lessons = library.lessons()

const reviewedAt = Instant.fromEpochMilliseconds(Date.parse('2026-12-20T09:00:00Z'))

const recalled = (wordId: string): HeldCard => {
  const card = MemoryCard.restore({
    state: 'review',
    step: null,
    stability: 5,
    difficulty: 5,
    lastReviewAt: reviewedAt,
    lastRating: 'good',
    enteredAt: reviewedAt,
    retainedAt: null,
  })
  assert(card.ok)
  return { wordId, card: card.value }
}

const isCallOpenAfter = (lastLessonId: LessonId): boolean => {
  const studied = lessons.slice(0, lessons.findIndex(({ id }) => id === lastLessonId) + 1)
  const cards = studied.flatMap(({ words }) => words.map(({ id }) => recalled(id)))
  return callPhrasesOf(story, { lessons, cards, repliedCalls: [] }, reviewedAt, {
    memory: defaultMemoryTerms,
    keptSecondsBeforeDue: library.keptSecondsBeforeDue(),
  }).ok
}

const lemmasAllowingWordsBetween = (allowed: boolean): ReadonlyArray<string> =>
  story.units.filter((unit) => unit.allowsWordsBetween === allowed).map(({ forms }) => forms[0])

describe('readStoryFile', () => {
  it("reads Dana's first line word for word", () => {
    expect(story.firstLine).toBe(
      "Finally! The client moved the demo to three o'clock today, and you're not at your desk. What happened?",
    )
  })

  it('reads the units that take words between', () => {
    expect(lemmasAllowingWordsBetween(true)).toEqual([
      'find out',
      'work out',
      'pick up',
      'take over',
      'bring up',
      'figure out',
      'put off',
    ])
  })

  it('reads the units whose words stay side by side', () => {
    expect(lemmasAllowingWordsBetween(false)).toEqual([
      'come up',
      'turn out',
      'end up',
      'get back',
      'show up',
      'break down',
      'run out',
      'follow up',
      'go ahead',
    ])
  })

  it('opens a call with the third unit, at lesson 47', () => {
    expect([isCallOpenAfter('lesson-46'), isCallOpenAfter('lesson-47')]).toEqual([false, true])
  })
})

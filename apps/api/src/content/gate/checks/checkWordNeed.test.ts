import { describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { contentOf, entryOf } from '../contentGate.testSupport'
import { readGateContent } from '../readGateContent'
import { checkWordNeed } from './checkWordNeed'

const shippedContent = apiPackagePath('content/')

const chromeWords = Array.from({ length: 80 }, (_, index) =>
  entryOf(`chrome-${index + 1}`, `chrome${index + 1}`, `This is chrome${index + 1}.`),
)

const chromeShelf = Array.from(
  { length: 16 },
  (_, index) =>
    [
      `chrome-lesson-${index + 1}`,
      chromeWords.slice(index * 5, index * 5 + 5).map(({ id }) => id),
    ] as const,
)

describe('content gate check 11, the word need', () => {
  it('passes on the shipped content', () => {
    expect(checkWordNeed(readGateContent(shippedContent))).toEqual([])
  })

  it('passes when the lessons teach exactly the words the top level needs', () => {
    const content = contentOf({ lexicon: chromeWords, lessons: chromeShelf, chromeLessonCount: 16 })
    expect(checkWordNeed(content)).toEqual([])
  })

  it('fails when level 10 needs more words than the lessons teach', () => {
    const content = contentOf({
      lexicon: chromeWords,
      lessons: chromeShelf,
      chromeLessonCount: 16,
      wordNeed: { fromLevel: 3, perLevel: 11, retainedFromLevel: 7 },
    })
    expect(checkWordNeed(content)).toEqual([
      'the lessons teach 80 words, short of the 88 level 10 needs',
    ])
  })

  it('fails when the top level of any building needs more words', () => {
    const content = contentOf({
      lexicon: chromeWords,
      lessons: chromeShelf,
      chromeLessonCount: 16,
      topBuildingLevel: 11,
    })
    expect(checkWordNeed(content)).toEqual([
      'the lessons teach 80 words, short of the 90 level 11 needs',
    ])
  })
})

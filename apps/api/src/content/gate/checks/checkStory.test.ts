import type { StoryContent } from '@mygame/contracts'
import { describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import type { GateContent } from '../GateContent'
import { readGateContent } from '../readGateContent'
import { contentGateFailuresOf } from './contentGateFailuresOf'

const shipped = readGateContent(apiPackagePath('content/'))

const withStory = (broken: Partial<StoryContent>): GateContent => ({
  ...shipped,
  story: { ...shipped.story, ...broken },
})

const withFirstUnit = (broken: Partial<StoryContent['units'][number]>): GateContent => {
  const [first, ...others] = shipped.story.units
  return withStory({
    units: first === undefined ? [] : [{ ...first, ...broken }, ...others],
  })
}

describe('checkStory', () => {
  it('fails a story with a unit outside the lexicon', () => {
    expect(contentGateFailuresOf(withFirstUnit({ wordId: 'word-9999' }))).toEqual([
      'story the-demo-moved: word-9999 is not in the lexicon',
    ])
  })

  it('fails a story whose unit lists another form before its lemma', () => {
    const inflectedFirst = withFirstUnit({ forms: ['found out', 'find out'] })

    expect(contentGateFailuresOf(inflectedFirst)).toEqual([
      'story the-demo-moved: word-128 lists found out first, not its lemma find out',
    ])
  })

  it('fails a story whose first line holds one of its units', () => {
    const firstLine = 'We found the bug out. What happened?'

    expect(contentGateFailuresOf(withStory({ firstLine }))).toEqual([
      'story the-demo-moved: its first line holds find out',
    ])
  })
})

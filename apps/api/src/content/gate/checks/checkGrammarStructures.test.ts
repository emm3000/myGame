import { describe, expect, it } from 'vitest'
import type { LexiconEntry } from '../../infrastructure/json/readLessonContentFiles'
import {
  afterLessonOne,
  entryOf,
  lessonOneStructures,
  structureOf,
  textOf,
} from '../contentGate.testSupport'
import { checkGrammar } from './checkGrammar'

const newHolding = (frame: string, extra: Partial<LexiconEntry> = {}): LexiconEntry =>
  entryOf('word-1', 'new', frame, { partOfSpeech: 'adjective', ...extra })

const withNew = (entry: LexiconEntry) => afterLessonOne(lessonOneStructures, entry)

const adjectiveHolding = (lemma: string, frame: string) => {
  const content = withNew(entryOf('word-1', lemma, frame, { partOfSpeech: 'adjective' }))
  return { ...content, forms: new Map([...content.forms, [lemma, new Set([lemma])]]) }
}

const unadmitted = (held: string, structure: string): string =>
  `word-1: frame holds ${held}, ${structure}, a structure grammar.json does not admit`

describe('content gate check 6, grammar: structures grammar.json does not admit', () => {
  it.each([
    ['used to with a verb', 'We used to work at home.', 'used to work'],
    ['used to with a verb', 'There used to be food at home.', 'used to be'],
    ['so with an adjective', 'Why is my home so new?', 'so new'],
    ['more with an adjective', 'This home is more new than my school.', 'more new'],
  ])('fails a frame holding %s: %s', (structure, frame, held) => {
    expect(checkGrammar(withNew(newHolding(frame)))).toEqual([unadmitted(held, structure)])
  })

  it('fails a structure a no card sense entry names', () => {
    const named = newHolding('Why is my home so new?', {
      frames: [
        {
          frame: 'Why is my home so new?',
          gappedFrame: 'Why is my home so ____?',
          noCardSense: ['so'],
        },
      ],
    })

    expect(checkGrammar(withNew(named))).toEqual([unadmitted('so new', 'so with an adjective')])
  })

  it('fails a text sentence holding a structure grammar.json does not admit', () => {
    const content = {
      ...withNew(newHolding('My home is new.')),
      texts: [textOf('lesson-2', ['We used to work at home.'])],
    }

    expect(checkGrammar(content)).toEqual([
      'text-1: text holds used to work, used to with a verb, a structure grammar.json does not admit',
    ])
  })

  it('passes so as a conjunction before a pronoun', () => {
    expect(checkGrammar(withNew(newHolding('We work, so we have new food.')))).toEqual([])
  })

  it('passes so before a determiner the lexicon files as an adjective', () => {
    expect(checkGrammar(adjectiveHolding('few', 'So few work at home.'))).toEqual([])
  })

  it.each([
    ['little', 'We have so little food.'],
    ['enough', 'We work, so enough food is at home.'],
    ['one', 'We work, so one of us is at home.'],
  ])('passes so before %s as a quantifier: %s', (quantifier, frame) => {
    expect(checkGrammar(adjectiveHolding(quantifier, frame))).toEqual([])
  })

  it('fails so before little as an adjective', () => {
    expect(checkGrammar(adjectiveHolding('little', 'My home is so little.'))).toEqual([
      unadmitted('so little', 'so with an adjective'),
    ])
  })

  it('fails so before little when a comma ends the clause before a noun', () => {
    expect(checkGrammar(adjectiveHolding('little', 'My home is so little, food is far.'))).toEqual([
      unadmitted('so little', 'so with an adjective'),
    ])
  })

  it('fails more before little as an adjective', () => {
    expect(checkGrammar(adjectiveHolding('little', 'This is a more little home.'))).toEqual([
      unadmitted('more little', 'more with an adjective'),
    ])
  })

  it('passes more as a quantifier before its noun', () => {
    expect(checkGrammar(withNew(newHolding('We need more food.')))).toEqual([])
  })

  it('passes more as a quantifier before an adjective and its noun', () => {
    expect(checkGrammar(withNew(newHolding('We have more new food.')))).toEqual([])
  })

  it('fails an article before more, an adjective and a noun', () => {
    expect(checkGrammar(withNew(newHolding('This is a more new home.')))).toEqual([
      unadmitted('more new', 'more with an adjective'),
    ])
  })

  it('fails a possessive before more, an adjective and a noun', () => {
    expect(checkGrammar(withNew(newHolding('This is my more new home.')))).toEqual([
      unadmitted('more new', 'more with an adjective'),
    ])
  })

  it('fails more with an adjective when a comma ends the clause before a noun', () => {
    const pluralsAdmitted = [...lessonOneStructures, structureOf('lesson-1', [], ['plural'])]
    const beforeNextClause = newHolding('This is more new, homes are far.')

    expect(checkGrammar(afterLessonOne(pluralsAdmitted, beforeNextClause))).toEqual([
      unadmitted('more new', 'more with an adjective'),
    ])
  })

  it('fails much between a determiner and more with an adjective', () => {
    expect(checkGrammar(withNew(newHolding('This is a much more new home.')))).toEqual([
      unadmitted('more new', 'more with an adjective'),
    ])
  })

  it('passes more as a quantifier in the more ..., the more ...', () => {
    const pluralsAdmitted = [...lessonOneStructures, structureOf('lesson-1', [], ['plural'])]
    const correlative = newHolding('The more new homes we have, the more food we need.')

    expect(checkGrammar(afterLessonOne(pluralsAdmitted, correlative))).toEqual([])
  })

  it('passes a definition holding used to with a verb, which a passive also spells', () => {
    const defined = newHolding('My home is new.', { definition: 'often used to work at home' })

    expect(checkGrammar(withNew(defined))).toEqual([])
  })
})

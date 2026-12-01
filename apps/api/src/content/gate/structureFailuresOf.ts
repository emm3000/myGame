import type { LexiconEntry } from '../infrastructure/json/readLessonContentFiles'
import { type GrammarPassage, isSpokenPassage } from './grammarPassagesOf'
import type { GrammarTerms } from './grammarTermsOf'
import { grammarCardEntryOf, grammarWordOf } from './grammarWordOf'

type Window = ReadonlyArray<string | undefined>

type StructurePattern = {
  readonly name: string
  readonly heldLength: number
  readonly matches: (window: Window, passage: GrammarPassage, terms: GrammarTerms) => boolean
}

const frameWordVerbs: ReadonlySet<string> = new Set(['be', 'have', 'do'])

const articles: ReadonlySet<string> = new Set(['a', 'an', 'the'])

const isPartOfSpeech =
  (partOfSpeech: LexiconEntry['partOfSpeech']) =>
  (token: string | undefined, passage: GrammarPassage, terms: GrammarTerms): boolean =>
    grammarCardEntryOf(token, passage, terms)?.partOfSpeech === partOfSpeech

const determinersFiledAsAdjectives: ReadonlySet<string> = new Set([
  'another',
  'both',
  'each',
  'every',
  'few',
])

const isAdjective = (
  token: string | undefined,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean => {
  const entry = grammarCardEntryOf(token, passage, terms)
  return entry?.partOfSpeech === 'adjective' && !determinersFiledAsAdjectives.has(entry.lemma)
}

const isNoun = isPartOfSpeech('noun')

const isVerb = isPartOfSpeech('verb')

const isVerbInItsOwnForm = (
  token: string | undefined,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean => {
  const word = grammarWordOf(token, passage, terms)
  return (
    word !== undefined &&
    word === token &&
    (frameWordVerbs.has(word) || isVerb(token, passage, terms))
  )
}

const unadmittedPatterns: ReadonlyArray<StructurePattern> = [
  {
    name: 'used to with a verb',
    heldLength: 3,
    matches: ([, used, to, verb], passage, terms) =>
      used === 'used' && to === 'to' && isVerbInItsOwnForm(verb, passage, terms),
  },
  {
    name: 'so with an adjective',
    heldLength: 2,
    matches: ([, so, adjective], passage, terms) =>
      so === 'so' && isAdjective(adjective, passage, terms),
  },
  {
    name: 'more with an adjective',
    heldLength: 2,
    matches: ([before, more, adjective, after], passage, terms) =>
      more === 'more' &&
      isAdjective(adjective, passage, terms) &&
      ((before !== undefined && articles.has(before)) || !isNoun(after, passage, terms)),
  },
]

const sentenceFailures = (
  sentence: ReadonlyArray<string>,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> =>
  sentence.flatMap((_, start) => {
    const window = [sentence[start - 1], sentence[start], sentence[start + 1], sentence[start + 2]]
    return unadmittedPatterns
      .filter(({ matches }) => matches(window, passage, terms))
      .map(
        ({ name, heldLength }) =>
          `${passage.label}: ${passage.kind} holds ${sentence.slice(start, start + heldLength).join(' ')}, ${name}, a structure grammar.json does not admit`,
      )
  })

export const structureFailuresOf = (
  passages: ReadonlyArray<GrammarPassage>,
  terms: GrammarTerms,
): ReadonlyArray<string> =>
  passages
    .filter(isSpokenPassage)
    .flatMap((passage) =>
      passage.sentences.flatMap((sentence) => sentenceFailures(sentence, passage, terms)),
    )

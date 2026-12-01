import type { LexiconEntry } from '../infrastructure/json/readLessonContentFiles'
import { type GrammarPassage, isSpokenPassage } from './grammarPassagesOf'
import type { GrammarTerms } from './grammarTermsOf'
import { grammarCardEntryOf, grammarWordOf } from './grammarWordOf'

type Window = ReadonlyArray<string | undefined>

type StructurePattern = {
  readonly name: string
  readonly heldLength: number
  readonly matches: (
    window: Window,
    passage: GrammarPassage,
    terms: GrammarTerms,
    sentence: ReadonlyArray<string>,
  ) => boolean
}

const frameWordVerbs: ReadonlySet<string> = new Set(['be', 'have', 'do'])

const determinersBeforeAComparative: ReadonlySet<string> = new Set([
  'a',
  'an',
  'the',
  'my',
  'your',
  'his',
  'her',
  'its',
  'our',
  'their',
])

const isPartOfSpeech =
  (partOfSpeech: LexiconEntry['partOfSpeech']) =>
  (token: string | undefined, passage: GrammarPassage, terms: GrammarTerms): boolean =>
    grammarCardEntryOf(token, passage, terms)?.partOfSpeech === partOfSpeech

const determinersFiledAsAdjectives: ReadonlySet<string> = new Set([
  'another',
  'both',
  'each',
  'enough',
  'every',
  'few',
  'little',
  'one',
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

const isDeterminer = (token: string | undefined): boolean =>
  token !== undefined && determinersBeforeAComparative.has(token)

const isComparativeCorrelative = (sentence: ReadonlyArray<string>): boolean =>
  sentence.filter((token, index) => token === 'the' && sentence[index + 1] === 'more').length > 1

const isDeterminedComparative = (
  [twoBefore, before]: Window,
  sentence: ReadonlyArray<string>,
): boolean => {
  const determiner = before === 'much' ? twoBefore : before
  if (determiner === 'the' && isComparativeCorrelative(sentence)) {
    return false
  }
  return isDeterminer(determiner)
}

const unadmittedPatterns: ReadonlyArray<StructurePattern> = [
  {
    name: 'used to with a verb',
    heldLength: 3,
    matches: ([, , used, to, verb], passage, terms) =>
      used === 'used' && to === 'to' && isVerbInItsOwnForm(verb, passage, terms),
  },
  {
    name: 'so with an adjective',
    heldLength: 2,
    matches: ([, , so, adjective], passage, terms) =>
      so === 'so' && isAdjective(adjective, passage, terms),
  },
  {
    name: 'more with an adjective',
    heldLength: 2,
    matches: (window, passage, terms, sentence) => {
      const [, , more, adjective, after] = window
      return (
        more === 'more' &&
        isAdjective(adjective, passage, terms) &&
        (isDeterminedComparative(window, sentence) || !isNoun(after, passage, terms))
      )
    },
  },
]

const sentenceFailures = (
  sentence: ReadonlyArray<string>,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> =>
  sentence.flatMap((_, start) => {
    const window = [-2, -1, 0, 1, 2].map((offset) => sentence[start + offset])
    return unadmittedPatterns
      .filter(({ matches }) => matches(window, passage, terms, sentence))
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

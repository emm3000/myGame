import type { LexiconEntry } from '../infrastructure/json/readLessonContentFiles'
import { type GrammarPassage, isSpokenPassage } from './grammarPassagesOf'
import type { GrammarTerms } from './grammarTermsOf'
import { grammarCardEntryOf, grammarWordOf } from './grammarWordOf'

type Sentence = ReadonlyArray<string>

type StructurePattern = {
  readonly name: string
  readonly heldLength: number
  readonly matches: (
    sentence: Sentence,
    start: number,
    passage: GrammarPassage,
    terms: GrammarTerms,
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

const isComparativeCorrelative = (sentence: Sentence): boolean =>
  sentence.filter((token, index) => token === 'the' && sentence[index + 1] === 'more').length > 1

const isDeterminedComparative = (sentence: Sentence, start: number): boolean => {
  const before = sentence[start - 1]
  const determiner = before === 'much' ? sentence[start - 2] : before
  if (determiner === 'the' && isComparativeCorrelative(sentence)) {
    return false
  }
  return isDeterminer(determiner)
}

const isLittleQuantifyingItsNoun = (
  adjective: string | undefined,
  after: string | undefined,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean => adjective === 'little' && isNoun(after, passage, terms)

const unadmittedPatterns: ReadonlyArray<StructurePattern> = [
  {
    name: 'used to with a verb',
    heldLength: 3,
    matches: (sentence, start, passage, terms) => {
      const [used, to, verb] = sentence.slice(start)
      return used === 'used' && to === 'to' && isVerbInItsOwnForm(verb, passage, terms)
    },
  },
  {
    name: 'so with an adjective',
    heldLength: 2,
    matches: (sentence, start, passage, terms) => {
      const [so, adjective, after] = sentence.slice(start)
      return (
        so === 'so' &&
        isAdjective(adjective, passage, terms) &&
        !isLittleQuantifyingItsNoun(adjective, after, passage, terms)
      )
    },
  },
  {
    name: 'more with an adjective',
    heldLength: 2,
    matches: (sentence, start, passage, terms) => {
      const [more, adjective, after] = sentence.slice(start)
      return (
        more === 'more' &&
        isAdjective(adjective, passage, terms) &&
        (isDeterminedComparative(sentence, start) || !isNoun(after, passage, terms))
      )
    },
  },
]

const sentenceFailures = (
  sentence: Sentence,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> =>
  sentence.flatMap((_, start) =>
    unadmittedPatterns
      .filter(({ matches }) => matches(sentence, start, passage, terms))
      .map(
        ({ name, heldLength }) =>
          `${passage.label}: ${passage.kind} holds ${sentence.slice(start, start + heldLength).join(' ')}, ${name}, a structure grammar.json does not admit`,
      ),
  )

export const structureFailuresOf = (
  passages: ReadonlyArray<GrammarPassage>,
  terms: GrammarTerms,
): ReadonlyArray<string> =>
  passages
    .filter(isSpokenPassage)
    .flatMap((passage) =>
      passage.sentences.flatMap((sentence) => sentenceFailures(sentence, passage, terms)),
    )

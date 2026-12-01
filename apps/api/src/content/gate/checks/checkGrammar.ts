import { readingOf } from '../../infrastructure/json/readingOf'
import type { LexiconEntry } from '../../infrastructure/json/readLessonContentFiles'
import type { HaveBefore } from '../CardWordFormContext'
import { cardWordFormOf } from '../cardWordFormOf'
import type { GateContent } from '../GateContent'
import { type GrammarPassage, grammarPassagesOf } from '../grammarPassagesOf'
import { clauseBreak } from '../grammarSentencesOf'
import { type GrammarTerms, grammarTermsOf } from '../grammarTermsOf'
import { grammarCardEntryOf, grammarWordOf } from '../grammarWordOf'
import { haveBeforeOf, type SubjectWords } from '../haveBeforeOf'
import { inventoryFailuresOf } from '../inventoryFailuresOf'
import { negativeFailuresOf } from '../negativeFailuresOf'
import { structureFailuresOf } from '../structureFailuresOf'
import { subjectPronouns } from '../subjectPronouns'

type PassageToken = {
  readonly token: string
  readonly previous: string | undefined
  readonly next: string | undefined
  readonly haveBefore: HaveBefore
}

const isAdmittedBy = (admittedAt: number | undefined, { position }: GrammarPassage): boolean =>
  admittedAt !== undefined && admittedAt <= position

const articleOf = (inflection: string): string => (/^[-aeiou]/.test(inflection) ? 'an' : 'a')

const inflectionFailures = (
  token: string,
  inflection: string,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> => {
  const admittedAt = terms.inflectionsAdmittedAt.get(inflection)
  if (isAdmittedBy(admittedAt, passage)) {
    return []
  }
  const label =
    inflection === token ? 'an inflection' : `${articleOf(inflection)} ${inflection} inflection`
  const holding = `${passage.label}: ${passage.kind} holds ${token}, ${label}`
  return admittedAt === undefined
    ? [`${holding} no structure admits`]
    : [`${holding} admitted after ${passage.lessonId}`]
}

const frameWordFormFailures = (
  token: string,
  word: string,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> => {
  if (token !== word) {
    return inflectionFailures(token, token, passage, terms)
  }
  return isAdmittedBy(terms.frameWordsAdmittedAt.get(word), passage)
    ? []
    : [
        `${passage.label}: ${passage.kind} holds ${token}, a frame word admitted after ${passage.lessonId}`,
      ]
}

const cardWordFailures = (
  { token, haveBefore }: PassageToken,
  entry: LexiconEntry,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> => {
  const form = cardWordFormOf(token, entry, { irregularVerbs: terms.irregularVerbs, haveBefore })
  switch (form.kind) {
    case 'ungated':
      return []
    case 'inflected':
      return inflectionFailures(token, form.inflection, passage, terms)
    case 'unlistedPast':
      return [
        `${passage.label}: ${passage.kind} holds ${token}, a form of ${entry.lemma} the irregular verb list does not name`,
      ]
  }
}

const isContractionPiece = (token: string): boolean => token.startsWith("'") || token === "n't"

const isFrameWordToken = (
  token: string | undefined,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean => {
  const word = grammarWordOf(token, passage, terms)
  return word !== undefined && terms.frameWordsAdmittedAt.has(word)
}

const isBeHost = (
  previous: string | undefined,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean =>
  isFrameWordToken(previous, passage, terms) ||
  grammarCardEntryOf(previous, passage, terms)?.partOfSpeech === 'adverb'

const pastInflections: ReadonlySet<string> = new Set(['-ed', 'irregular past', 'past participle'])

const isPastForm = (
  token: string | undefined,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean => {
  const entry = grammarCardEntryOf(token, passage, terms)
  if (token === undefined || entry?.partOfSpeech !== 'verb') {
    return false
  }
  const form = cardWordFormOf(token, entry, {
    irregularVerbs: terms.irregularVerbs,
    haveBefore: "'s",
  })
  return form.kind === 'inflected' && pastInflections.has(form.inflection)
}

const pieceFailures = (
  { token, previous, next }: PassageToken,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> => {
  const isPossessive =
    token === "'s" && !isBeHost(previous, passage, terms) && !isPastForm(next, passage, terms)
  return inflectionFailures(token, isPossessive ? "possessive 's" : token, passage, terms)
}

const isAntecedent = (word: string, terms: GrammarTerms): boolean =>
  !terms.clauseLinkingWords.has(word) && terms.cardWords.get(word)?.partOfSpeech !== 'adverb'

const isObjectRelative = (
  { token, previous, next }: PassageToken,
  passage: GrammarPassage,
  terms: GrammarTerms,
): boolean => {
  if (
    token !== 'that' ||
    previous === undefined ||
    next === undefined ||
    !subjectPronouns.has(next)
  ) {
    return false
  }
  const antecedent = grammarWordOf(previous, passage, terms)
  return antecedent === undefined || isAntecedent(antecedent, terms)
}

const tokenFailures = (
  passageToken: PassageToken,
  passage: GrammarPassage,
  terms: GrammarTerms,
): ReadonlyArray<string> => {
  const { token } = passageToken
  if (isContractionPiece(token)) {
    return pieceFailures(passageToken, passage, terms)
  }
  const reading = readingOf(token, passage, terms.reading)
  if (reading.kind !== 'word') {
    return []
  }
  if (isObjectRelative(passageToken, passage, terms)) {
    return inflectionFailures(token, 'object relative that', passage, terms)
  }
  if (terms.frameWordsAdmittedAt.has(reading.word)) {
    return frameWordFormFailures(token, reading.word, passage, terms)
  }
  const cardWord = terms.cardWords.get(reading.word)
  return cardWord === undefined ? [] : cardWordFailures(passageToken, cardWord, passage, terms)
}

const subjectWordsOf = (passage: GrammarPassage, terms: GrammarTerms): SubjectWords => ({
  isNoun: (token) => grammarCardEntryOf(token, passage, terms)?.partOfSpeech === 'noun',
  isFrameWord: (token) => isFrameWordToken(token, passage, terms),
})

const passageTokensOf = (
  sentence: ReadonlyArray<string>,
  subjectWords: SubjectWords,
): ReadonlyArray<PassageToken> =>
  sentence
    .filter((token) => token !== clauseBreak)
    .map((token, index, words) => ({
      token,
      previous: words[index - 1],
      next: words[index + 1],
      haveBefore: haveBeforeOf(words.slice(0, index), subjectWords),
    }))

const passageFailures = (passage: GrammarPassage, terms: GrammarTerms): ReadonlyArray<string> =>
  passage.sentences.flatMap((sentence) =>
    passageTokensOf(sentence, subjectWordsOf(passage, terms)).flatMap((passageToken) =>
      tokenFailures(passageToken, passage, terms),
    ),
  )

export const checkGrammar = (content: GateContent): ReadonlyArray<string> => {
  const terms = grammarTermsOf(content)
  const passages = grammarPassagesOf(content)
  return [
    ...inventoryFailuresOf(content),
    ...passages.flatMap((passage) => passageFailures(passage, terms)),
    ...negativeFailuresOf(passages),
    ...structureFailuresOf(passages, terms),
  ]
}

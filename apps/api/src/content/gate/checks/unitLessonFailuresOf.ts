import { lemmaWordsOf } from '@mygame/domain'
import type { LessonOfFiles, LexiconEntry } from '../../infrastructure/json/readLessonContentFiles'

const fewestUnits = 5

const mostUnits = 9

export type UnitTerms = {
  readonly taught: ReadonlySet<string>
  readonly admittedAt: ReadonlyMap<string, number>
}

const readinessFailures = (
  lessonId: string,
  position: number,
  { lemma }: LexiconEntry,
  { taught, admittedAt }: UnitTerms,
): ReadonlyArray<string> =>
  lemmaWordsOf(lemma).flatMap((word) => {
    const admission = admittedAt.get(word)
    if (admission !== undefined) {
      return admission > 0 && admission <= position
        ? []
        : [`${lessonId}: ${lemma} holds ${word}, a frame word admitted after ${lessonId}`]
    }
    return taught.has(word)
      ? []
      : [`${lessonId}: ${lemma} holds ${word}, a word no earlier lesson teaches`]
  })

const sharedVerbFailures = (
  lessonId: string,
  words: ReadonlyArray<LexiconEntry>,
): ReadonlyArray<string> => {
  const phrasalVerbs = new Map<string, ReadonlyArray<string>>()
  for (const { lemma } of words.filter(({ partOfSpeech }) => partOfSpeech === 'verb')) {
    const [verb = lemma] = lemmaWordsOf(lemma)
    phrasalVerbs.set(verb, [...(phrasalVerbs.get(verb) ?? []), lemma])
  }
  return [...phrasalVerbs]
    .filter(([, lemmas]) => lemmas.length > 1)
    .map(
      ([verb, lemmas]) =>
        `${lessonId}: the phrasal verbs ${lemmas.join(' and ')} share their verb ${verb}`,
    )
}

export const unitLessonFailuresOf = (
  { content, words }: LessonOfFiles,
  position: number,
  terms: UnitTerms,
): ReadonlyArray<string> => [
  ...(words.length >= fewestUnits && words.length <= mostUnits
    ? []
    : [`${content.id}: teaches ${words.length} units, not ${fewestUnits} to ${mostUnits}`]),
  ...words.flatMap((entry) => readinessFailures(content.id, position, entry, terms)),
  ...sharedVerbFailures(content.id, words),
]

import { BANDS, isUnitLemma } from '@mygame/domain'
import { isRankOfBand } from '../../infrastructure/json/bandOfRank'
import { frameWordsOf } from '../../infrastructure/json/frameWordsOf'
import { isUnitLesson } from '../../infrastructure/json/isUnitLesson'
import { isWorkLesson } from '../../infrastructure/json/isWorkLesson'
import type { LessonOfFiles, LexiconEntry } from '../../infrastructure/json/readLessonContentFiles'
import { frameWordAdmissionsOf } from '../frameWordAdmissionsOf'
import type { GateContent } from '../GateContent'
import { type UnitTerms, unitLessonFailuresOf } from './unitLessonFailuresOf'

const windowSize = 30

const lessonSize = 5

const lastLessonLimit = 10

const unitLessonSpacing = 2

const firstSpokenOrderLesson = 48

const unlistedSpokenRank = Number.MAX_SAFE_INTEGER

type UntaughtBand = { readonly band: number; readonly untaught: ReadonlyArray<string> }

const bandsOf = ({ ranks, grammar }: GateContent): ReadonlyArray<ReadonlyArray<string>> => {
  const frameWords = frameWordsOf(grammar)
  const cardWords = [...ranks]
    .filter(([lemma]) => !frameWords.has(lemma))
    .sort(([, a], [, b]) => a - b)
  return BANDS.map((band) =>
    cardWords.filter(([, rank]) => isRankOfBand(rank, band)).map(([lemma]) => lemma),
  )
}

const currentBand = (
  bands: ReadonlyArray<ReadonlyArray<string>>,
  taught: ReadonlySet<string>,
): UntaughtBand | undefined =>
  bands
    .map((lemmas, index) => ({
      band: index + 1,
      untaught: lemmas.filter((lemma) => !taught.has(lemma)),
    }))
    .find(({ untaught }) => untaught.length > 0)

const inSpokenOrder = (
  { band, untaught }: UntaughtBand,
  spokenRanks: ReadonlyMap<string, number>,
): UntaughtBand => {
  const spokenRankOf = (lemma: string): number => spokenRanks.get(lemma) ?? unlistedSpokenRank
  return { band, untaught: [...untaught].sort((a, b) => spokenRankOf(a) - spokenRankOf(b)) }
}

const windowOf = (
  position: number,
  bands: ReadonlyArray<ReadonlyArray<string>>,
  taught: ReadonlySet<string>,
  { spokenRanks }: GateContent,
): UntaughtBand | undefined => {
  const current = currentBand(bands, taught)
  return current === undefined || position < firstSpokenOrderLesson
    ? current
    : inSpokenOrder(current, spokenRanks)
}

const wordFailures = (
  lessonId: string,
  { lemma, isOffList }: LexiconEntry,
  { band, untaught }: UntaughtBand,
): ReadonlyArray<string> => {
  if (isOffList === true) {
    return [`${lessonId}: ${lemma} is off-list, which only a work lesson teaches`]
  }
  if (untaught.slice(0, windowSize).includes(lemma.toLowerCase())) {
    return []
  }
  return [
    `${lessonId}: ${lemma} is not among the ${windowSize} lowest-ranked untaught card words of band ${band}`,
  ]
}

const bandLessonFailures = (
  { content, words }: LessonOfFiles,
  current: UntaughtBand,
): ReadonlyArray<string> => {
  const [head] = current.untaught
  const expectedCount =
    current.untaught.length < lastLessonLimit ? current.untaught.length : lessonSize
  const holdsHead = head === undefined || words.some(({ lemma }) => lemma.toLowerCase() === head)
  return [
    ...(holdsHead
      ? []
      : [
          `${content.id}: does not hold ${head}, the lowest-ranked untaught card word of band ${current.band}`,
        ]),
    ...words.flatMap((entry) => wordFailures(content.id, entry, current)),
    ...(words.length === expectedCount
      ? []
      : [`${content.id}: teaches ${words.length} card words, not ${expectedCount}`]),
  ]
}

const lessonCountOf = (count: number): string => `${count} lesson${count === 1 ? '' : 's'}`

const chromeCountFailures = ({ curriculum }: GateContent): ReadonlyArray<string> => {
  const { chromeLessonCount, lessonIds } = curriculum
  return chromeLessonCount <= lessonIds.length
    ? []
    : [
        `curriculum counts ${chromeLessonCount} chrome lessons but lists ${lessonCountOf(lessonIds.length)}`,
      ]
}

const chromeWordFailures = (lessonId: string, entry: LexiconEntry): ReadonlyArray<string> => {
  if (isUnitLemma(entry.lemma)) {
    return [
      `${lessonId}: teaches the multi-word unit ${entry.lemma}, which no chrome lesson teaches`,
    ]
  }
  if (entry.source === 'work') {
    return [`${lessonId}: teaches the work word ${entry.lemma}, which no chrome lesson teaches`]
  }
  return entry.isOffList === true
    ? [`${lessonId}: ${entry.lemma} is off-list, which only a work lesson teaches`]
    : []
}

const chromeLessonFailures = ({ content, words }: LessonOfFiles): ReadonlyArray<string> =>
  words.flatMap((entry) => chromeWordFailures(content.id, entry))

const workLessonFailures = ({ content, words }: LessonOfFiles): ReadonlyArray<string> =>
  words.length === lessonSize
    ? []
    : [`${content.id}: teaches ${words.length} work words, not ${lessonSize}`]

const spacingFailures = ({ lessons, curriculum }: GateContent): ReadonlyArray<string> => {
  const unitLessons = lessons.flatMap((lesson, index) =>
    index >= curriculum.chromeLessonCount && isUnitLesson(lesson)
      ? [{ id: lesson.content.id, index }]
      : [],
  )
  return unitLessons.slice(1).flatMap((later, previous) => {
    const earlier = unitLessons[previous]
    if (earlier === undefined) {
      return []
    }
    const between = later.index - earlier.index - 1
    return between >= unitLessonSpacing
      ? []
      : [
          `${later.id}: comes ${lessonCountOf(between)} after the unit lesson ${earlier.id}, not at least ${unitLessonSpacing}`,
        ]
  })
}

const lessonFailures = (
  lesson: LessonOfFiles,
  index: number,
  current: UntaughtBand | undefined,
  terms: UnitTerms,
  { curriculum }: GateContent,
): ReadonlyArray<string> => {
  if (index < curriculum.chromeLessonCount) {
    return chromeLessonFailures(lesson)
  }
  if (isUnitLesson(lesson)) {
    return unitLessonFailuresOf(lesson, index + 1, terms)
  }
  if (lesson.words.some(({ lemma }) => isUnitLemma(lemma))) {
    return [`${lesson.content.id}: mixes multi-word units with single words`]
  }
  if (isWorkLesson(lesson)) {
    return workLessonFailures(lesson)
  }
  if (lesson.words.some(({ source }) => source === 'work')) {
    return [`${lesson.content.id}: mixes work words with words of the order`]
  }
  return current === undefined
    ? [`${lesson.content.id}: comes after every band is taught`]
    : bandLessonFailures(lesson, current)
}

export const checkOrder = (content: GateContent): ReadonlyArray<string> => {
  const bands = bandsOf(content)
  const admittedAt = frameWordAdmissionsOf(content)
  const taught = new Set<string>()
  const failures = content.lessons.flatMap((lesson, index) => {
    const found = lessonFailures(
      lesson,
      index,
      windowOf(index + 1, bands, taught, content),
      { taught, admittedAt },
      content,
    )
    for (const { lemma } of lesson.words) {
      taught.add(lemma.toLowerCase())
    }
    return found
  })
  return [...chromeCountFailures(content), ...failures, ...spacingFailures(content)]
}

import { ReviewAnswerRequestSchema } from '@mygame/contracts'
import { lemmaWordsOf } from '@mygame/domain'
import { readingOf } from '../../infrastructure/json/readingOf'
import { type ReadingTerms, readingTermsOf } from '../../infrastructure/json/readingTermsOf'
import { framePlacementsOf, type LessonFrame } from '../framePlacementsOf'
import { type FrameRuleTerms, frameRuleTermsOf } from '../frameRuleTermsOf'
import type { GateContent } from '../GateContent'
import { gappedFrameOf, lemmaGapsOf, lemmaPatternOf } from '../gappedFrameOf'
import { readingFailuresOf } from '../readingFailuresOf'
import { repeatedGapWordFailuresOf } from '../repeatedGapWordFailuresOf'
import { tokensOf } from '../tokensOf'

type FrameTerms = FrameRuleTerms & {
  readonly reading: ReadingTerms
}

const termsOf = (content: GateContent): FrameTerms => ({
  ...frameRuleTermsOf(content),
  reading: readingTermsOf(content),
})

const otherWordFailures = (
  token: string,
  word: string,
  frame: LessonFrame,
  terms: FrameTerms,
): ReadonlyArray<string> => {
  const admittedAt = terms.admittedAt.get(word)
  if (admittedAt !== undefined) {
    return admittedAt > 0 && admittedAt <= frame.position
      ? []
      : [`${frame.label}: frame holds ${token}, a frame word admitted after ${frame.lessonId}`]
  }
  const taughtAt = terms.taughtAt.get(word)
  return taughtAt !== undefined && taughtAt < frame.position
    ? []
    : [`${frame.label}: frame holds ${token}, a word no earlier lesson teaches`]
}

const lemmaFailures = (
  occurrences: ReadonlyArray<string>,
  { entry, frame, gappedFrame, label }: LessonFrame,
): ReadonlyArray<string> => {
  const words = lemmaWordsOf(entry.lemma)
  const [held, ...others] = occurrences
  if (held === undefined || others.length > 0) {
    return [`${label}: frame holds ${entry.lemma} ${occurrences.length} times, not once`]
  }
  if (held !== words.join(' ')) {
    return [`${label}: frame holds ${entry.lemma} as ${held}, not in its own form`]
  }
  if (!lemmaPatternOf(entry.lemma).test(frame)) {
    return [`${label}: frame holds ${entry.lemma} with its words apart, not together`]
  }
  return gappedFrameOf(entry.lemma, frame) === gappedFrame
    ? []
    : [
        `${label}: gapped frame is not its frame with ${entry.lemma} replaced by ${lemmaGapsOf(entry.lemma)}`,
      ]
}

const lengthFailures = ({ frame, label }: LessonFrame): ReadonlyArray<string> =>
  ReviewAnswerRequestSchema.shape.answer.safeParse(frame).success
    ? []
    : [`${label}: frame is ${frame.length} characters long, more than an answer holds`]

const noCardSenseFailures = ({ frame, noCardSense, label }: LessonFrame): ReadonlyArray<string> => {
  const tokens = tokensOf(frame)
  return noCardSense
    .filter((form) => !tokens.includes(form))
    .map((form) => `${label}: names ${form} in no card sense, a token its frame does not hold`)
}

const frameFailures = (frame: LessonFrame, terms: FrameTerms): ReadonlyArray<string> => {
  const words = lemmaWordsOf(frame.entry.lemma)
  const readings = tokensOf(frame.frame).map((token) => ({
    token,
    reading: readingOf(token, frame.entry, terms.reading),
  }))
  const starts = readings.flatMap((_, start) =>
    words.every((word, offset) => {
      const reading = readings[start + offset]?.reading
      return reading?.kind === 'word' && reading.word === word
    })
      ? [start]
      : [],
  )
  const held = new Set(starts.flatMap((start) => words.map((_, offset) => start + offset)))
  const failures = readings.flatMap(({ token, reading }, index) => {
    if (reading.kind !== 'word') {
      return readingFailuresOf(token, reading, { label: frame.label, kind: 'frame' })
    }
    return held.has(index) ? [] : otherWordFailures(token, reading.word, frame, terms)
  })
  const occurrences = starts.map((start) =>
    readings
      .slice(start, start + words.length)
      .map(({ token }) => token)
      .join(' '),
  )
  return [
    ...failures,
    ...lemmaFailures(occurrences, frame),
    ...lengthFailures(frame),
    ...noCardSenseFailures(frame),
  ]
}

export const checkFrames = (content: GateContent): ReadonlyArray<string> => {
  const terms = termsOf(content)
  const { frames, failures } = framePlacementsOf(content)
  return [
    ...failures,
    ...frames.flatMap((frame) => frameFailures(frame, terms)),
    ...repeatedGapWordFailuresOf(frames),
  ]
}

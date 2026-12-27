import {
  type DomainError,
  dueInstantOf,
  glossOf,
  type Instant,
  type LessonId,
  type MemoryTerms,
  ok,
  type Result,
  type ReviewOutcome,
  type WordComparison,
} from '@mygame/domain'

export type RetainedLessonView = {
  readonly lessonId: LessonId
  readonly words: ReadonlyArray<string>
}

type ShownWord = {
  readonly word: string
  readonly gloss: string
  readonly dueAt: Instant
  readonly stableWordCount: number
  readonly retainedWordCount: number
}

export type ReviewVerdictView =
  | { readonly kind: 'nearMiss' }
  | { readonly kind: 'comparison'; readonly comparison: WordComparison }
  | (ShownWord & { readonly kind: 'close' })
  | (ShownWord & { readonly kind: 'wrong'; readonly frame: string | null })
  | (ShownWord & {
      readonly kind: 'correct'
      readonly retainedLesson: RetainedLessonView | null
      readonly frame: string | null
    })

export const gatherReviewVerdict = (
  { answered, word, scaffold, retainedLessonWords }: ReviewOutcome,
  terms: MemoryTerms,
): Result<ReviewVerdictView, DomainError> => {
  if (answered.kind === 'nearMiss') {
    return ok({ kind: 'nearMiss' })
  }
  if (answered.kind === 'compared') {
    return ok({ kind: 'comparison', comparison: answered.comparison })
  }
  const dueAt = dueInstantOf(answered.card, terms)
  if (!dueAt.ok) {
    return dueAt
  }
  const shown = {
    word: word.acceptedForms[0],
    gloss: glossOf(word, scaffold),
    dueAt: dueAt.value,
    stableWordCount: answered.stableWordCount,
    retainedWordCount: answered.retainedWordCount,
  }
  if (answered.rating === 'again') {
    return ok({ ...shown, kind: 'wrong', frame: answered.wholeFrame })
  }
  if (answered.sentenceGrade === 'close') {
    return ok({ ...shown, kind: 'close' })
  }
  const { retainedLesson, wholeFrame } = answered
  return ok({
    ...shown,
    kind: 'correct',
    retainedLesson:
      retainedLesson === undefined
        ? null
        : { lessonId: retainedLesson.lessonId, words: retainedLessonWords },
    frame: wholeFrame,
  })
}

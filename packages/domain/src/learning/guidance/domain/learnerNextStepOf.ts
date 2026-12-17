import type { DomainError } from '#DomainError'
import type { MemoryTerms } from '#memory/domain/MemoryTerms'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { Band } from '../../curriculum/domain/Band'
import type { BandCatalog } from '../../curriculum/domain/BandCatalog'
import { isLessonPlacedOut } from '../../curriculum/domain/isLessonPlacedOut'
import type { HeldCard } from '../../domain/HeldCard'
import type { Lesson } from '../../domain/Lesson'
import { openTextsOf } from '../../frames/domain/openTextsOf'
import type { Text } from '../../frames/domain/Text'
import { type DueCard, dueCardsAt } from '../../reviews/domain/dueCardsAt'
import { type ReviewFormat, reviewFormatOf } from '../../reviews/domain/ReviewFormat'
import { readFirstOf } from '../../reviews/domain/readFirstOf'
import type { LearnerNextStep, LearnerStepText } from './LearnerNextStep'

export type LearnerStepReading = {
  readonly at: Instant
  readonly cards: ReadonlyArray<HeldCard>
  readonly placedOutBands: ReadonlyArray<Band>
}

export type LearnerStepTerms = {
  readonly lessons: ReadonlyArray<Lesson>
  readonly texts: ReadonlyArray<Text>
  readonly bands: Pick<BandCatalog, 'bandOfLesson'>
  readonly memoryTerms: MemoryTerms
}

const newestTextOf = (
  { cards, placedOutBands }: LearnerStepReading,
  { lessons, texts, bands }: LearnerStepTerms,
): LearnerStepText | null => {
  const [newest] = openTextsOf(texts, { curriculum: lessons, cards, placedOutBands, bands })
  return newest === undefined
    ? null
    : { id: newest.id, title: newest.title, fromLessonId: newest.fromLessonId }
}

const lessonToStudyOf = (
  { cards, placedOutBands }: LearnerStepReading,
  { lessons, bands }: LearnerStepTerms,
): Lesson | undefined => {
  const heldWordIds = new Set(cards.map(({ wordId }) => wordId))
  return lessons.find(
    (lesson) =>
      !isLessonPlacedOut(lesson, placedOutBands, bands) &&
      lesson.words.some(({ id }) => !heldWordIds.has(id)),
  )
}

const countsByFormatOf = (due: ReadonlyArray<DueCard>): Readonly<Record<ReviewFormat, number>> => {
  const formats = due.map(({ card }) => reviewFormatOf(card))
  const countOf = (counted: ReviewFormat): number =>
    formats.filter((format) => format === counted).length
  return {
    recognition: countOf('recognition'),
    recall: countOf('recall'),
    sentence: countOf('sentence'),
  }
}

export const learnerNextStepOf = (
  reading: LearnerStepReading,
  terms: LearnerStepTerms,
): Result<LearnerNextStep, DomainError> => {
  const due = dueCardsAt(reading.cards, reading.at, terms.memoryTerms)
  if (!due.ok) {
    return due
  }
  const lesson = lessonToStudyOf(reading, terms)
  if (due.value.length > 0) {
    return ok({
      kind: 'reviews',
      count: due.value.length,
      formats: countsByFormatOf(due.value),
      readFirst: readFirstOf(terms.lessons, due.value),
      lessonId: lesson?.id ?? null,
    })
  }
  const text = newestTextOf(reading, terms)
  return ok(
    lesson === undefined
      ? { kind: 'caughtUp', reason: 'lessonsDone', text }
      : { kind: 'lessonToStudy', lessonId: lesson.id, text },
  )
}

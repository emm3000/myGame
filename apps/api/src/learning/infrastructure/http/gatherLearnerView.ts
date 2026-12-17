import type { LessonLibrary } from '@mygame/domain'
import {
  type BandLine,
  bandLinesOf,
  type ChromePhase,
  chromePhaseOf,
  type DomainError,
  type Instant,
  type LearnerNextStep,
  type LearnerSnapshot,
  learnerNextStepOf,
  type MemoryTerms,
  nextDueAtOf,
  ok,
  openTextsOf,
  placedOutBandsOf,
  type Result,
  type RetainedWords,
  retainedWordCountOf,
  retainedWordsOf,
  stableWordCountOf,
  type Text,
  wordsKeptForReviewOf,
} from '@mygame/domain'
import { gatherLearnerLessons, type LearnerLessonView } from './gatherLearnerLessons'

export type LearnerView = {
  readonly lessons: ReadonlyArray<LearnerLessonView>
  readonly texts: ReadonlyArray<Text>
  readonly bandLines: ReadonlyArray<BandLine>
  readonly retainedWords: RetainedWords | null
  readonly stableWordCount: number
  readonly retainedWordCount: number
  readonly nextStep: LearnerNextStep
  readonly chromePhase: ChromePhase
  readonly nextDueAt: Instant | null
}

export const gatherLearnerView = (
  snapshot: LearnerSnapshot,
  lessons: LessonLibrary,
  memoryTerms: MemoryTerms,
): Result<LearnerView, DomainError> => {
  const { at, cards, retainedLessons, bandStarts, scaffold } = snapshot
  const placedOutBands = placedOutBandsOf(snapshot.placementScores)
  const curriculum = lessons.lessons()
  const nextStep = learnerNextStepOf(
    { at, cards, placedOutBands },
    { lessons: curriculum, texts: lessons.texts(), bands: lessons, memoryTerms },
  )
  if (!nextStep.ok) {
    return nextStep
  }
  const nextDueAt = nextDueAtOf(cards, at, memoryTerms)
  if (!nextDueAt.ok) {
    return nextDueAt
  }
  const keptWordIds = wordsKeptForReviewOf(cards, at, {
    memory: memoryTerms,
    keptSecondsBeforeDue: lessons.keptSecondsBeforeDue(),
  })
  if (!keptWordIds.ok) {
    return keptWordIds
  }
  return ok({
    lessons: gatherLearnerLessons(
      snapshot,
      { placedOutBands, keptWordIds: keptWordIds.value },
      lessons,
    ),
    texts: openTextsOf(lessons.texts(), { curriculum, cards, placedOutBands, bands: lessons }),
    bandLines: bandLinesOf(bandStarts, cards, { lessons, bands: lessons }),
    retainedWords: retainedWordsOf(curriculum, retainedLessons, cards),
    stableWordCount: stableWordCountOf(cards),
    retainedWordCount: retainedWordCountOf(cards),
    nextStep: nextStep.value,
    chromePhase: chromePhaseOf(scaffold, lessons.chromeLessons(), cards, retainedLessons),
    nextDueAt: nextDueAt.value,
  })
}

import type { CallBudgetCatalog } from '#learning/calls/domain/CallBudgetCatalog'
import type { BandCatalog } from '#learning/curriculum/domain/BandCatalog'
import type { LessonCatalog } from '#learning/curriculum/domain/LessonCatalog'
import type { Lesson } from '#learning/domain/Lesson'
import type { FeedbackBudgetCatalog } from '#learning/feedback/domain/FeedbackBudgetCatalog'
import type { FrameCatalog } from '#learning/frames/domain/FrameCatalog'
import type { KeepGoingTerms } from '#learning/frames/domain/KeepGoingTerms'
import type { TextCatalog } from '#learning/frames/domain/TextCatalog'
import type { WordsToWorkOnTerms } from '#learning/words/domain/WordsToWorkOnTerms'
import type { PlacementWordCatalog } from '#placement/domain/PlacementWordCatalog'

export type LessonTopic = 'work' | 'dayToDay'

export type ShelvedLesson = Lesson & {
  readonly theme: string
  readonly topic: LessonTopic
}

export type LessonLibrary = LessonCatalog &
  BandCatalog &
  PlacementWordCatalog &
  FrameCatalog &
  TextCatalog &
  FeedbackBudgetCatalog &
  CallBudgetCatalog & {
    lessons(): ReadonlyArray<ShelvedLesson>
    chromeLessons(): ReadonlyArray<ShelvedLesson>
    keepGoingTerms(): KeepGoingTerms
    keptSecondsBeforeDue(): number
    wordsToWorkOnTerms(): WordsToWorkOnTerms
  }

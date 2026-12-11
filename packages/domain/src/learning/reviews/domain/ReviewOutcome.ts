import type { LessonWord } from '../../domain/Lesson'
import type { Scaffold } from '../../scaffold/domain/Scaffold'
import type { AnsweredReview } from './AnsweredReview'

export type ReviewOutcome = {
  readonly answered: AnsweredReview
  readonly word: LessonWord
  readonly scaffold: Scaffold
  readonly retainedLessonWords: ReadonlyArray<string>
}

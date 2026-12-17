import type { LessonId } from '../../domain/Lesson'
import type { Text } from '../../frames/domain/Text'
import type { ReviewFormat } from '../../reviews/domain/ReviewFormat'

export type LearnerStepText = Pick<Text, 'id' | 'title' | 'fromLessonId'>

export type LearnerNextStep =
  | {
      readonly kind: 'reviews'
      readonly count: number
      readonly formats: Readonly<Record<ReviewFormat, number>>
      readonly readFirst: ReadonlyArray<LessonId>
      readonly lessonId: LessonId | null
    }
  | {
      readonly kind: 'lessonToStudy'
      readonly lessonId: LessonId
      readonly text: LearnerStepText | null
    }
  | {
      readonly kind: 'caughtUp'
      readonly reason: 'lessonsDone'
      readonly text: LearnerStepText | null
    }

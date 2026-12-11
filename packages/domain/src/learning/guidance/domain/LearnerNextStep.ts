import type { LessonId } from '../../domain/Lesson'
import type { Text } from '../../frames/domain/Text'

export type LearnerStepText = Pick<Text, 'id' | 'title'>

export type LearnerNextStep =
  | {
      readonly kind: 'reviews'
      readonly count: number
      readonly readFirst: ReadonlyArray<LessonId>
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

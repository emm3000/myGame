import type { Instant } from '#time/Instant'
import type { LessonId } from '../../domain/Lesson'

export type RetainedLesson = {
  readonly lessonId: LessonId
  readonly retainedAt: Instant
}

import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { RetainedLesson } from './RetainedLesson'

export interface RetainedLessonRepository {
  retainedLessonsOf(playerId: PlayerId): Promise<Result<ReadonlyArray<RetainedLesson>, DomainError>>
  save(playerId: PlayerId, lesson: RetainedLesson): Promise<Result<void, DomainError>>
}

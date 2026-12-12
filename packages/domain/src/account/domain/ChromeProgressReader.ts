import type { LessonId, WordId } from '#learning/domain/Lesson'
import type { PlayerId } from '#player/PlayerId'

export type ChromeProgress = {
  readonly cards: ReadonlyArray<{ readonly wordId: WordId }>
  readonly retainedLessons: ReadonlyArray<{ readonly lessonId: LessonId }>
}

export interface ChromeProgressReader {
  chromeProgressOf(playerId: PlayerId): Promise<ChromeProgress | undefined>
}

import type { LessonId, WordId } from '#learning/domain/Lesson'
import type { PlayerId } from '#player/PlayerId'
import type { ChromeProgress, ChromeProgressReader } from '../domain/ChromeProgressReader'

const byText = (left: string, right: string): number => (left < right ? -1 : Number(left > right))

export class MemoryChromeProgressReader implements ChromeProgressReader {
  private readonly players = new Set<PlayerId>()
  private readonly cards = new Map<PlayerId, ReadonlyArray<WordId>>()
  private readonly retainedLessons = new Map<PlayerId, ReadonlyArray<LessonId>>()

  async chromeProgressOf(playerId: PlayerId): Promise<ChromeProgress | undefined> {
    if (!this.players.has(playerId)) {
      return undefined
    }
    return {
      cards: [...(this.cards.get(playerId) ?? [])].sort(byText).map((wordId) => ({ wordId })),
      retainedLessons: [...(this.retainedLessons.get(playerId) ?? [])]
        .sort(byText)
        .map((lessonId) => ({ lessonId })),
    }
  }

  addPlayer(playerId: PlayerId): void {
    this.players.add(playerId)
  }

  holdCard(playerId: PlayerId, wordId: WordId): void {
    this.cards.set(playerId, [...(this.cards.get(playerId) ?? []), wordId])
  }

  retainLesson(playerId: PlayerId, lessonId: LessonId): void {
    this.retainedLessons.set(playerId, [...(this.retainedLessons.get(playerId) ?? []), lessonId])
  }
}

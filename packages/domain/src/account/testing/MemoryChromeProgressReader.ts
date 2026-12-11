import type { LessonId, WordId } from '#learning/domain/Lesson'
import type { PlayerId } from '#player/PlayerId'
import type { Instant } from '#time/Instant'
import type { ChromeProgress, ChromeProgressReader } from '../domain/ChromeProgressReader'

type RunningLesson = NonNullable<ChromeProgress['lessonSlot']>

const byText = (left: string, right: string): number => (left < right ? -1 : Number(left > right))

export class MemoryChromeProgressReader implements ChromeProgressReader {
  private readonly players = new Set<PlayerId>()
  private readonly towns = new Set<PlayerId>()
  private readonly cards = new Map<PlayerId, ReadonlyArray<WordId>>()
  private readonly retainedLessons = new Map<PlayerId, ReadonlyArray<LessonId>>()
  private readonly lessons = new Map<PlayerId, RunningLesson>()

  async chromeProgressOf(playerId: PlayerId): Promise<ChromeProgress | undefined> {
    if (!this.players.has(playerId)) {
      return undefined
    }
    return {
      cards: [...(this.cards.get(playerId) ?? [])].sort(byText).map((wordId) => ({ wordId })),
      retainedLessons: [...(this.retainedLessons.get(playerId) ?? [])]
        .sort(byText)
        .map((lessonId) => ({ lessonId })),
      lessonSlot: this.towns.has(playerId) ? (this.lessons.get(playerId) ?? null) : null,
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

  foundTown(playerId: PlayerId): void {
    this.towns.add(playerId)
  }

  runLesson(playerId: PlayerId, lessonId: LessonId, finishesAt: Instant): void {
    this.lessons.set(playerId, { lessonId, finishesAt })
  }
}

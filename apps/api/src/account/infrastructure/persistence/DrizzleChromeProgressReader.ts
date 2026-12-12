import type { ChromeProgress, ChromeProgressReader, PlayerId } from '@mygame/domain'
import { eq, sql } from 'drizzle-orm'
import { cards, retainedLessons } from '#learning/infrastructure/persistence/learningTables'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { players } from './accountTables'

export class DrizzleChromeProgressReader implements ChromeProgressReader {
  constructor(private readonly database: PostgresSession) {}

  async chromeProgressOf(playerId: PlayerId): Promise<ChromeProgress | undefined> {
    const [row] = await this.database
      .select({
        wordIds: sql<
          ReadonlyArray<string>
        >`coalesce((SELECT array_agg(${cards.wordId} ORDER BY ${cards.wordId} COLLATE "C") FROM ${cards} WHERE ${cards.playerId} = ${players.id}), '{}')`,
        lessonIds: sql<
          ReadonlyArray<string>
        >`coalesce((SELECT array_agg(${retainedLessons.lessonId} ORDER BY ${retainedLessons.lessonId} COLLATE "C") FROM ${retainedLessons} WHERE ${retainedLessons.playerId} = ${players.id}), '{}')`,
      })
      .from(players)
      .where(eq(players.id, playerId))
    if (row === undefined) {
      return undefined
    }
    return {
      cards: row.wordIds.map((wordId) => ({ wordId })),
      retainedLessons: row.lessonIds.map((lessonId) => ({ lessonId })),
    }
  }
}

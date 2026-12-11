import {
  type ChromeProgress,
  type ChromeProgressReader,
  Instant,
  type PlayerId,
} from '@mygame/domain'
import { eq, sql } from 'drizzle-orm'
import { cards, retainedLessons } from '#learning/infrastructure/persistence/learningTables'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { townLessonSlots } from '#town/infrastructure/persistence/schoolTables'
import { towns } from '#town/infrastructure/persistence/townTables'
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
        slotLessonId: townLessonSlots.lessonId,
        slotFinishesAt: townLessonSlots.finishesAt,
      })
      .from(players)
      .leftJoin(towns, eq(towns.playerId, players.id))
      .leftJoin(townLessonSlots, eq(townLessonSlots.townId, towns.id))
      .where(eq(players.id, playerId))
    if (row === undefined) {
      return undefined
    }
    const { wordIds, lessonIds, slotLessonId, slotFinishesAt } = row
    return {
      cards: wordIds.map((wordId) => ({ wordId })),
      retainedLessons: lessonIds.map((lessonId) => ({ lessonId })),
      lessonSlot:
        slotLessonId === null || slotFinishesAt === null
          ? null
          : {
              lessonId: slotLessonId,
              finishesAt: Instant.fromEpochMilliseconds(slotFinishesAt.getTime()),
            },
    }
  }
}

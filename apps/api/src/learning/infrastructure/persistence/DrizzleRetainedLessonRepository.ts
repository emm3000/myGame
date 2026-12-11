import {
  type DomainError,
  Instant,
  ok,
  type PlayerId,
  type Result,
  type RetainedLesson,
  type RetainedLessonRepository,
} from '@mygame/domain'
import { asc, eq, sql } from 'drizzle-orm'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { retainedLessons } from './learningTables'

export class DrizzleRetainedLessonRepository implements RetainedLessonRepository {
  constructor(private readonly database: PostgresSession) {}

  async retainedLessonsOf(
    playerId: PlayerId,
  ): Promise<Result<ReadonlyArray<RetainedLesson>, DomainError>> {
    const rows = await this.database
      .select({ lessonId: retainedLessons.lessonId, retainedAt: retainedLessons.retainedAt })
      .from(retainedLessons)
      .where(eq(retainedLessons.playerId, playerId))
      .orderBy(asc(retainedLessons.retainedAt), sql`${retainedLessons.lessonId} COLLATE "C"`)
    return ok(
      rows.map(({ lessonId, retainedAt }) => ({
        lessonId,
        retainedAt: Instant.fromEpochMilliseconds(retainedAt.getTime()),
      })),
    )
  }

  async save(playerId: PlayerId, lesson: RetainedLesson): Promise<Result<void, DomainError>> {
    await this.database
      .insert(retainedLessons)
      .values({
        playerId,
        lessonId: lesson.lessonId,
        retainedAt: new Date(lesson.retainedAt.epochMilliseconds),
      })
      .onConflictDoNothing({ target: [retainedLessons.playerId, retainedLessons.lessonId] })
    return ok(undefined)
  }
}

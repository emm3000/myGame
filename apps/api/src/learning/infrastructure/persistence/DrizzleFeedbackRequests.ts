import {
  type CountedRequest,
  type FeedbackEnd,
  type FeedbackRequest,
  type FeedbackRequestId,
  type FeedbackRequests,
  Instant,
  type SentenceFeedback,
} from '@mygame/domain'
import { and, asc, eq, gt, isNotNull, isNull } from 'drizzle-orm'
import type { PostgresSession } from '#platform/infrastructure/persistence/connectPostgres'
import { sentenceFeedbackRequests } from './feedbackTables'

type StoredAnswer = {
  readonly kind: SentenceFeedback['kind'] | null
  readonly correction: string | null
}

const feedbackFromRow = ({ kind, correction }: StoredAnswer): SentenceFeedback | undefined => {
  if (kind === 'corrected') {
    return correction === null ? undefined : { kind, correction }
  }
  return kind === null ? undefined : { kind }
}

const endColumnsOf = (end: FeedbackEnd) => {
  if (end.kind === 'failed') {
    return { failure: end.failure }
  }
  const { feedback, ...usage } = end.answer
  return {
    ...usage,
    kind: feedback.kind,
    correction: feedback.kind === 'corrected' ? feedback.correction : null,
  }
}

export class DrizzleFeedbackRequests implements FeedbackRequests {
  constructor(private readonly database: PostgresSession) {}

  async answerFor(reading: string): Promise<SentenceFeedback | undefined> {
    const [found] = await this.database
      .select({
        kind: sentenceFeedbackRequests.kind,
        correction: sentenceFeedbackRequests.correction,
      })
      .from(sentenceFeedbackRequests)
      .where(
        and(
          eq(sentenceFeedbackRequests.reading, reading),
          isNotNull(sentenceFeedbackRequests.kind),
        ),
      )
      .orderBy(asc(sentenceFeedbackRequests.askedAt))
      .limit(1)
    return found === undefined ? undefined : feedbackFromRow(found)
  }

  async requestsAfter(since: Instant): Promise<ReadonlyArray<CountedRequest>> {
    const rows = await this.database
      .select({
        playerId: sentenceFeedbackRequests.playerId,
        askedAt: sentenceFeedbackRequests.askedAt,
      })
      .from(sentenceFeedbackRequests)
      .where(gt(sentenceFeedbackRequests.askedAt, new Date(since.epochMilliseconds)))
    return rows.map(({ playerId, askedAt }) => ({
      playerId,
      askedAt: Instant.fromEpochMilliseconds(askedAt.getTime()),
    }))
  }

  async record(request: FeedbackRequest): Promise<void> {
    await this.database.insert(sentenceFeedbackRequests).values({
      id: request.id,
      playerId: request.playerId,
      wordId: request.wordId,
      sentence: request.sentence,
      reading: request.reading,
      askedAt: new Date(request.askedAt.epochMilliseconds),
    })
  }

  async recordEnd(requestId: FeedbackRequestId, end: FeedbackEnd): Promise<void> {
    await this.database
      .update(sentenceFeedbackRequests)
      .set(endColumnsOf(end))
      .where(
        and(
          eq(sentenceFeedbackRequests.id, requestId),
          isNull(sentenceFeedbackRequests.kind),
          isNull(sentenceFeedbackRequests.failure),
        ),
      )
  }
}

import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { IdGenerator } from '#platform/domain/IdGenerator'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import { mutateLearner } from '../../application/mutateLearner'
import type { AnsweredCall } from '../domain/AnsweredCall'
import type { Call, CallId } from '../domain/Call'
import type { CallOffer } from '../domain/CallPhrase'
import type { CallStores } from '../domain/CallStores'
import { admitCall, type CallTerms } from './admitCall'

export type AnswerCallDependencies = CallTerms & {
  readonly clock: Clock
  readonly ids: IdGenerator
  readonly unitOfWork: UnitOfWork<CallStores>
}

const answeredCall = (
  id: CallId,
  playerId: PlayerId,
  storyId: string,
  phrases: CallOffer,
  answeredAt: Instant,
): Call => ({
  id,
  playerId,
  storyId,
  phraseWordIds: phrases.map(({ wordId }) => wordId),
  saidWordIds: [],
  answeredAt,
  firstReplyAt: undefined,
  finishedAt: undefined,
  replyCount: 0,
  requestCount: 0,
  usage: undefined,
  lastFailure: undefined,
})

export class AnswerCall {
  constructor(private readonly dependencies: AnswerCallDependencies) {}

  async execute(playerId: PlayerId): Promise<Result<AnsweredCall, DomainError>> {
    const { clock, ids, story, unitOfWork } = this.dependencies
    return mutateLearner(
      playerId,
      async (stores) => {
        const answeredAt = clock.now()
        const phrases = await admitCall(playerId, stores, this.dependencies, answeredAt)
        if (!phrases.ok) {
          return phrases
        }
        const callId = ids.newId()
        await stores.calls.recordAnswered(
          answeredCall(callId, playerId, story.id, phrases.value, answeredAt),
        )
        return ok({ callId, phrases: phrases.value, firstLine: story.firstLine })
      },
      unitOfWork,
    )
  }
}

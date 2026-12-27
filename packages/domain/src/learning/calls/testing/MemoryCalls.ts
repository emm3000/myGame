import type { PlayerId } from '#player/PlayerId'
import type { Instant } from '#time/Instant'
import type { Call, CallId, RepliedCall } from '../domain/Call'
import type { Calls } from '../domain/Calls'

export class MemoryCalls implements Calls {
  private readonly calls = new Map<CallId, Call>()

  async find(callId: CallId): Promise<Call | undefined> {
    return this.calls.get(callId)
  }

  async repliedCallsAfter(since: Instant): Promise<ReadonlyArray<RepliedCall>> {
    return this.repliedCalls().filter(
      ({ firstReplyAt }) => firstReplyAt.epochMilliseconds > since.epochMilliseconds,
    )
  }

  async repliedCallsBy(playerId: PlayerId): Promise<ReadonlyArray<RepliedCall>> {
    return this.repliedCalls().filter((call) => call.playerId === playerId)
  }

  async recordAnswered(call: Call): Promise<void> {
    for (const { id, playerId, firstReplyAt } of this.calls.values()) {
      if (playerId === call.playerId && firstReplyAt === undefined) {
        this.calls.delete(id)
      }
    }
    this.calls.set(call.id, call)
  }

  async recordProgress(call: Call): Promise<void> {
    if (this.calls.has(call.id)) {
      this.calls.set(call.id, call)
    }
  }

  private repliedCalls(): ReadonlyArray<RepliedCall> {
    return [...this.calls.values()].flatMap(({ playerId, phraseWordIds, firstReplyAt }) =>
      firstReplyAt === undefined ? [] : [{ playerId, phraseWordIds, firstReplyAt }],
    )
  }
}

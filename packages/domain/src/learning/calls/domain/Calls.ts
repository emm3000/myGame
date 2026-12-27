import type { PlayerId } from '#player/PlayerId'
import type { Instant } from '#time/Instant'
import type { Call, CallId, RepliedCall } from './Call'

export interface Calls {
  find(callId: CallId): Promise<Call | undefined>
  repliedCallsAfter(since: Instant): Promise<ReadonlyArray<RepliedCall>>
  repliedCallsBy(playerId: PlayerId): Promise<ReadonlyArray<RepliedCall>>
  recordAnswered(call: Call): Promise<void>
  recordProgress(call: Call): Promise<void>
}

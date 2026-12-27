import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { Call } from './Call'
import type { CallExchange } from './CallTurn'
import { isGoodbyeDue } from './isGoodbyeDue'
import { isUnitSaid } from './isUnitSaid'
import { resendsLeftOf } from './resendsLeftOf'
import type { Story } from './Story'
import { unitsAskedFor } from './unitsAskedFor'

export type SentReply = {
  readonly turn: number
  readonly reply: string
  readonly exchanges: ReadonlyArray<CallExchange>
}

const callAfterNewReply = (
  call: Call,
  reply: string,
  story: Story,
  repliedAt: Instant,
): Result<Call, DomainError> => {
  if (isGoodbyeDue(call)) {
    return err({ kind: 'CallOver', callId: call.id })
  }
  const saidWordIds = unitsAskedFor(call, story)
    .filter((unit) => call.saidWordIds.includes(unit.wordId) || isUnitSaid(unit, reply))
    .map(({ wordId }) => wordId)
  return ok({
    ...call,
    saidWordIds,
    firstReplyAt: call.firstReplyAt ?? repliedAt,
    replyCount: call.replyCount + 1,
    requestCount: call.requestCount + 1,
  })
}

const callAfterResend = (call: Call): Result<Call, DomainError> =>
  resendsLeftOf(call) === 0
    ? err({ kind: 'CallOver', callId: call.id })
    : ok({ ...call, requestCount: call.requestCount + 1 })

export const callAfterReply = (
  call: Call,
  { turn, reply, exchanges }: SentReply,
  story: Story,
  repliedAt: Instant,
): Result<Call, DomainError> => {
  if (exchanges.length === turn - 1 && turn === call.replyCount + 1) {
    return callAfterNewReply(call, reply, story, repliedAt)
  }
  if (exchanges.length === turn - 1 && turn === call.replyCount) {
    return callAfterResend(call)
  }
  return err({ kind: 'ReplyRefused', fault: 'outOfTurn' })
}

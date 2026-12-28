import type { DomainError } from '#DomainError'
import type { Clock } from '#platform/domain/Clock'
import type { FailureSink } from '#platform/domain/FailureSink'
import type { UnitOfWork } from '#platform/domain/UnitOfWork'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import { mutateLearner } from '../../application/mutateLearner'
import type { Call, CallId } from '../domain/Call'
import type { CallBudgetCatalog } from '../domain/CallBudgetCatalog'
import type { CallerLineService } from '../domain/CallerLineService'
import type { CallProgress } from '../domain/CallProgress'
import type { CallStores } from '../domain/CallStores'
import { callAfterLine } from '../domain/callAfterLine'
import { callAfterReply, type SentReply } from '../domain/callAfterReply'
import { callTurnOf } from '../domain/callTurnOf'
import { callWindowStartAt } from '../domain/callWindowStartAt'
import { refuseReply } from '../domain/refuseReply'
import { refuseSpentCallBudget } from '../domain/refuseSpentCallBudget'
import { resendsLeftOf } from '../domain/resendsLeftOf'
import type { Story } from '../domain/Story'

export type ReplyToCallerCommand = SentReply & {
  readonly playerId: PlayerId
  readonly callId: CallId
}

export type ReplyToCallerDependencies = {
  readonly clock: Clock
  readonly story: Story
  readonly lessons: CallBudgetCatalog
  readonly unitOfWork: UnitOfWork<CallStores>
  readonly callerLines: CallerLineService
  readonly failureSink: FailureSink
}

const admitReply = (
  command: ReplyToCallerCommand,
  { clock, story, lessons, unitOfWork }: ReplyToCallerDependencies,
): Promise<Result<Call, DomainError>> => {
  const { playerId, callId } = command
  return mutateLearner(
    playerId,
    async ({ calls }) => {
      const call = await calls.find(callId)
      if (call === undefined || call.playerId !== playerId) {
        return err({ kind: 'UnknownCall', callId })
      }
      const repliedAt = clock.now()
      const replied = callAfterReply(call, command, story, repliedAt)
      if (!replied.ok) {
        return replied
      }
      if (call.firstReplyAt === undefined) {
        const counted = await calls.repliedCallsAfter(callWindowStartAt(repliedAt))
        const open = refuseSpentCallBudget(counted, playerId, lessons.callBudget())
        if (!open.ok) {
          return open
        }
      }
      await calls.recordProgress(replied.value)
      return replied
    },
    unitOfWork,
  )
}

const recordEnd = (
  { id, playerId }: Call,
  callAfterEnd: (stored: Call) => Call,
  unitOfWork: UnitOfWork<CallStores>,
): Promise<Result<Call, DomainError>> =>
  mutateLearner(
    playerId,
    async ({ calls }) => {
      const stored = await calls.find(id)
      if (stored === undefined) {
        return err({ kind: 'UnknownCall', callId: id })
      }
      const ended = callAfterEnd(stored)
      await calls.recordProgress(ended)
      return ok(ended)
    },
    unitOfWork,
  )

const askForLine = async (
  call: Call,
  command: ReplyToCallerCommand,
  { clock, story, unitOfWork, callerLines, failureSink }: ReplyToCallerDependencies,
): Promise<Result<CallProgress, DomainError>> => {
  const turn = callTurnOf(call, command, story)
  const answer = await callerLines.ask(turn)
  if (!answer.ok) {
    const { failure } = answer.error
    failureSink.write(`caller's line failed: ${failure}`)
    const failed = await recordEnd(
      call,
      (stored) => ({ ...stored, lastFailure: failure }),
      unitOfWork,
    )
    return failed.ok
      ? err({
          kind: 'CallUnavailable',
          resendsLeft: resendsLeftOf(failed.value),
          saidWordIds: failed.value.saidWordIds,
        })
      : failed
  }
  const { line, usage } = answer.value
  const written = await recordEnd(
    call,
    (stored) => callAfterLine(stored, usage, turn.isLast, clock.now()),
    unitOfWork,
  )
  return written.ok ? ok({ line, saidWordIds: call.saidWordIds, isLast: turn.isLast }) : written
}

export class ReplyToCaller {
  constructor(private readonly dependencies: ReplyToCallerDependencies) {}

  async execute(command: ReplyToCallerCommand): Promise<Result<CallProgress, DomainError>> {
    const readable = refuseReply(command.reply, command.exchanges)
    if (!readable.ok) {
      return readable
    }
    const admitted = await admitReply(command, this.dependencies)
    return admitted.ok ? askForLine(admitted.value, command, this.dependencies) : admitted
  }
}

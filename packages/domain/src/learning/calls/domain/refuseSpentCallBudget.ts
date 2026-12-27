import type { DomainError } from '#DomainError'
import type { PlayerId } from '#player/PlayerId'
import { err, ok, type Result } from '#Result'
import { Instant } from '#time/Instant'
import type { RepliedCall } from './Call'
import type { CallBudget } from './CallBudget'
import { CALL_WINDOW_MILLISECONDS } from './callWindowStartAt'

const opensAtOf = (calls: ReadonlyArray<RepliedCall>, allowed: number): ReadonlyArray<number> =>
  calls
    .map(({ firstReplyAt }) => firstReplyAt.epochMilliseconds + CALL_WINDOW_MILLISECONDS)
    .toSorted((earlier, later) => earlier - later)
    .slice(0, Math.max(0, calls.length - allowed + 1))

export const refuseSpentCallBudget = (
  calls: ReadonlyArray<RepliedCall>,
  playerId: PlayerId,
  { callsPerPlayer, callsPerGame }: CallBudget,
): Result<void, DomainError> => {
  const opensAt = [
    ...opensAtOf(
      calls.filter((call) => call.playerId === playerId),
      callsPerPlayer,
    ),
    ...opensAtOf(calls, callsPerGame),
  ]
  return opensAt.length === 0
    ? ok(undefined)
    : err({
        kind: 'CallBudgetSpent',
        nextAt: Instant.fromEpochMilliseconds(Math.max(...opensAt)),
      })
}

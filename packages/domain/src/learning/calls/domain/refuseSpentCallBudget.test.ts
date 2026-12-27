import { describe, expect, it } from 'vitest'
import type { PlayerId } from '#player/PlayerId'
import { Instant } from '#time/Instant'
import { MemoryCalls } from '../testing/MemoryCalls'
import { callWindowStartAt } from './callWindowStartAt'
import { refuseSpentCallBudget } from './refuseSpentCallBudget'

const now = Instant.fromEpochMilliseconds(Date.parse('2026-12-27T12:00:00Z'))

const hoursBefore = (hours: number): Instant =>
  Instant.fromEpochMilliseconds(now.epochMilliseconds - hours * 3_600_000)

const caller = 'player-1'
const otherPlayer = 'player-2'

type EarlierCall = {
  readonly playerId: PlayerId
  readonly firstReplyAt: Instant | undefined
}

const repliedBy = (
  playerId: PlayerId,
  ...hoursAgo: ReadonlyArray<number>
): ReadonlyArray<EarlierCall> =>
  hoursAgo.map((hours) => ({ playerId, firstReplyAt: hoursBefore(hours) }))

const refusalAfter = async (...earlier: ReadonlyArray<EarlierCall>) => {
  const calls = new MemoryCalls()
  for (const [index, { playerId, firstReplyAt }] of earlier.entries()) {
    await calls.recordAnswered({
      id: `call-${index}`,
      playerId,
      storyId: 'the-demo-moved',
      phraseWordIds: ['find out', 'come up', 'work out'],
      saidWordIds: [],
      answeredAt: hoursBefore(23.5),
      firstReplyAt,
      finishedAt: undefined,
      replyCount: firstReplyAt === undefined ? 0 : 1,
      requestCount: firstReplyAt === undefined ? 0 : 1,
      usage: undefined,
      lastFailure: undefined,
    })
  }
  const counted = await calls.repliedCallsAfter(callWindowStartAt(now))
  const open = refuseSpentCallBudget(counted, caller, { callsPerPlayer: 4, callsPerGame: 6 })
  return open.ok ? undefined : open.error
}

describe('refuseSpentCallBudget', () => {
  it('spends the budget with 4 calls of the player in 24 hours, until the oldest leaves them', async () => {
    expect(await refusalAfter(...repliedBy(caller, 3, 23, 2, 1))).toEqual({
      kind: 'CallBudgetSpent',
      nextAt: hoursBefore(-1),
    })
  })

  it('admits the fourth call of the player', async () => {
    expect(await refusalAfter(...repliedBy(caller, 23, 3, 2))).toBe(undefined)
  })

  it('spends the budget with 6 calls of all players in 24 hours, whoever made them', async () => {
    expect(await refusalAfter(...repliedBy(otherPlayer, 20, 5, 4, 3, 2, 1))).toEqual({
      kind: 'CallBudgetSpent',
      nextAt: hoursBefore(-4),
    })
  })

  it('admits the sixth call of all players', async () => {
    expect(await refusalAfter(...repliedBy(otherPlayer, 20, 5, 4, 3, 2))).toBe(undefined)
  })

  it('opens the next call when both counts allow it', async () => {
    const refusal = await refusalAfter(
      ...repliedBy(otherPlayer, 23, 22),
      ...repliedBy(caller, 20, 3, 2, 1),
    )

    expect(refusal).toEqual({ kind: 'CallBudgetSpent', nextAt: hoursBefore(-4) })
  })

  it('opens the next call once a count passed by one is under the budget again', async () => {
    expect(await refusalAfter(...repliedBy(otherPlayer, 23, 20, 5, 4, 3, 2, 1))).toEqual({
      kind: 'CallBudgetSpent',
      nextAt: hoursBefore(-4),
    })
  })

  it('stops counting a call 24 hours after its first reply', async () => {
    expect(await refusalAfter(...repliedBy(caller, 24, 3, 2, 1))).toBe(undefined)
  })

  it('spends nothing on a call with no reply', async () => {
    const unreplied = { playerId: caller, firstReplyAt: undefined }

    expect(await refusalAfter(...repliedBy(caller, 3, 2, 1), unreplied)).toBe(undefined)
  })
})

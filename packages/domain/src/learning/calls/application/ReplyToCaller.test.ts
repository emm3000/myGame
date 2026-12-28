import { describe, expect, it } from 'vitest'
import type { DomainError } from '#DomainError'
import type { Result } from '#Result'
import type { Call } from '../domain/Call'
import type { CallerLineService } from '../domain/CallerLineService'
import type { CallProgress } from '../domain/CallProgress'
import type { CallExchange } from '../domain/CallTurn'
import { type CallWorld, callWorld, hoursAfterOpening, learner } from '../testing/callWorld'
import { scriptedUsage } from '../testing/ScriptedCallerLines'
import { AnswerCall } from './AnswerCall'
import { ReplyToCaller } from './ReplyToCaller'

const plainReply = 'Give me an hour.'

const exchangesBefore = (turn: number): ReadonlyArray<CallExchange> =>
  Array.from({ length: turn - 1 }, () => ({ reply: plainReply, line: 'And then?' }))

const sendReply = (
  world: CallWorld,
  turn: number,
  reply = plainReply,
  exchanges = exchangesBefore(turn),
): Promise<Result<CallProgress, DomainError>> =>
  new ReplyToCaller(world).execute({ playerId: learner, callId: 'call-1', turn, reply, exchanges })

const answeredWorld = async (): Promise<CallWorld> => {
  const world = callWorld()
  await new AnswerCall(world).execute(learner)
  return world
}

const sendReplies = async (world: CallWorld, ...replies: ReadonlyArray<string>): Promise<void> => {
  for (const [index, reply] of replies.entries()) {
    await sendReply(world, index + 1, reply)
  }
}

const storedCall = (world: CallWorld): Promise<Call | undefined> => world.calls.find('call-1')

describe('ReplyToCaller', () => {
  it("answers the caller's next line", async () => {
    const world = await answeredWorld()
    world.callerLines.answerWith('How long do you need?')

    expect(await sendReply(world, 1)).toEqual({
      ok: true,
      value: { line: 'How long do you need?', saidWordIds: [], isLast: false },
    })
  })

  it('asks for the line with the conversation and the phrases still unsaid', async () => {
    const world = await answeredWorld()
    await sendReply(world, 1, 'I find out.')
    const exchanges = [{ reply: 'I find out.', line: 'How long do you need?' }]

    await sendReply(world, 2, plainReply, exchanges)

    expect(world.callerLines.asked[1]).toEqual({
      storyId: 'the-demo-moved',
      phrases: ['find out', 'come up', 'work out'],
      unsaid: ['come up', 'work out'],
      exchanges,
      reply: plainReply,
      isLast: false,
    })
  })

  it("the next turn's number is a new reply", async () => {
    const world = await answeredWorld()

    await sendReplies(world, plainReply, plainReply)

    expect(await storedCall(world)).toMatchObject({ replyCount: 2, requestCount: 2 })
  })

  it('a phrase said stays said', async () => {
    const world = await answeredWorld()

    await sendReplies(world, 'I find out.', plainReply, 'We work out.')

    expect((await storedCall(world))?.saidWordIds).toEqual(['find out', 'work out'])
  })

  it('the last number again is a resend that counts no second reply', async () => {
    const world = await answeredWorld()
    world.callerLines.failWith('RateLimited')
    await sendReply(world, 1)
    world.callerLines.answerWith('And then?')

    expect((await sendReply(world, 1)).ok).toBe(true)
    expect(await storedCall(world)).toMatchObject({ replyCount: 1, requestCount: 2 })
  })

  it('a resend counts no second reply when its line was written and never arrived', async () => {
    const world = await answeredWorld()
    await sendReplies(world, plainReply, plainReply)

    expect((await sendReply(world, 2)).ok).toBe(true)
    expect(await storedCall(world)).toMatchObject({ replyCount: 2, requestCount: 3 })
  })

  it('a resend keeps the instant of the first reply', async () => {
    const world = await answeredWorld()
    await sendReply(world, 1)
    world.letHoursPass(1)

    await sendReply(world, 1)

    expect((await storedCall(world))?.firstReplyAt).toEqual(hoursAfterOpening(0))
  })

  it.each([
    ['an earlier turn', 1],
    ['a turn past the next', 4],
    ['no turn', 0],
  ])('refuses the number of %s', async (_turn, turn) => {
    const world = await answeredWorld()
    await sendReplies(world, plainReply, plainReply)
    const before = await storedCall(world)

    expect(await sendReply(world, turn, plainReply, exchangesBefore(Math.max(turn, 1)))).toEqual({
      ok: false,
      error: { kind: 'ReplyRefused', fault: 'outOfTurn' },
    })
    expect(await storedCall(world)).toEqual(before)
  })

  it('refuses number zero before the first reply', async () => {
    const world = await answeredWorld()

    expect(await sendReply(world, 0, plainReply, [])).toEqual({
      ok: false,
      error: { kind: 'ReplyRefused', fault: 'outOfTurn' },
    })
  })

  it('refuses a conversation that does not hold every turn before the reply', async () => {
    const world = await answeredWorld()
    await sendReply(world, 1)

    expect(await sendReply(world, 2, plainReply, [])).toEqual({
      ok: false,
      error: { kind: 'ReplyRefused', fault: 'outOfTurn' },
    })
  })

  it('the third resend of a reply is refused and never reaches the service', async () => {
    const world = await answeredWorld()
    world.callerLines.failWith('RateLimited')
    await sendReply(world, 1)
    await sendReply(world, 1)
    await sendReply(world, 1)

    expect(await sendReply(world, 1)).toEqual({
      ok: false,
      error: { kind: 'CallOver', callId: 'call-1' },
    })
    expect(world.callerLines.asked).toHaveLength(3)
  })

  it('counts the two resends over the whole call', async () => {
    const world = await answeredWorld()
    await sendReply(world, 1)
    await sendReply(world, 1)
    await sendReply(world, 2)
    await sendReply(world, 2)

    expect(await sendReply(world, 2)).toEqual({
      ok: false,
      error: { kind: 'CallOver', callId: 'call-1' },
    })
    expect((await sendReply(world, 3)).ok).toBe(true)
  })

  it('a failed line says how many resends are left', async () => {
    const world = await answeredWorld()
    world.callerLines.failWith('RateLimited')

    expect([
      await sendReply(world, 1),
      await sendReply(world, 1),
      await sendReply(world, 1),
    ]).toEqual(
      [2, 1, 0].map((resendsLeft) => ({
        ok: false,
        error: { kind: 'CallUnavailable', resendsLeft, saidWordIds: [] },
      })),
    )
  })

  it('a failed line says which phrases were said, those of its own reply included', async () => {
    const world = await answeredWorld()
    await sendReply(world, 1, 'I find out.')
    world.callerLines.failWith('RateLimited')

    expect(await sendReply(world, 2, 'We work out.')).toEqual({
      ok: false,
      error: {
        kind: 'CallUnavailable',
        resendsLeft: 2,
        saidWordIds: ['find out', 'work out'],
      },
    })
  })

  it("stores and reports a failed line's name", async () => {
    const world = await answeredWorld()
    world.callerLines.failWith('RateLimited')

    await sendReply(world, 1)

    expect((await storedCall(world))?.lastFailure).toBe('RateLimited')
    expect(world.failures).toEqual(["caller's line failed: RateLimited"])
  })

  it('the sixth line is a goodbye', async () => {
    const world = await answeredWorld()

    await sendReplies(world, ...Array.from({ length: 6 }, () => plainReply))

    expect(world.callerLines.asked.map(({ isLast }) => isLast)).toEqual([
      false,
      false,
      false,
      false,
      false,
      true,
    ])
  })

  it('the third line is a goodbye when every phrase was said by then', async () => {
    const world = await answeredWorld()
    await sendReplies(world, 'We find out and work out.', 'I come up.')

    expect(await sendReply(world, 3)).toMatchObject({ ok: true, value: { isLast: true } })
    expect(world.callerLines.asked.map(({ isLast }) => isLast)).toEqual([false, false, true])
  })

  it('the reply that says the last phrase after the third brings the goodbye', async () => {
    const world = await answeredWorld()
    await sendReplies(world, 'We find out and work out.', plainReply, plainReply)

    expect(await sendReply(world, 4, 'I come up.')).toMatchObject({ value: { isLast: true } })
  })

  it('the call is finished once the goodbye is written', async () => {
    const world = await answeredWorld()
    await sendReplies(world, ...Array.from({ length: 5 }, () => plainReply))
    const beforeGoodbye = (await storedCall(world))?.finishedAt
    world.letHoursPass(1)

    await sendReply(world, 6)

    expect([beforeGoodbye, (await storedCall(world))?.finishedAt]).toEqual([
      undefined,
      hoursAfterOpening(1),
    ])
  })

  it('a goodbye that failed finishes nothing until its resend is written', async () => {
    const world = await answeredWorld()
    await sendReplies(world, ...Array.from({ length: 5 }, () => plainReply))
    world.callerLines.failWith('TimedOut')
    await sendReply(world, 6)
    const afterFailure = (await storedCall(world))?.finishedAt
    world.callerLines.answerWith('Bye.')

    await sendReply(world, 6)

    expect([afterFailure, (await storedCall(world))?.finishedAt]).toEqual([
      undefined,
      hoursAfterOpening(0),
    ])
  })

  it('a goodbye asked for again keeps the instant the call was finished', async () => {
    const world = await answeredWorld()
    await sendReplies(world, ...Array.from({ length: 6 }, () => plainReply))
    world.letHoursPass(1)

    expect((await sendReply(world, 6)).ok).toBe(true)
    expect((await storedCall(world))?.finishedAt).toEqual(hoursAfterOpening(0))
  })

  it('refuses a new reply after the goodbye', async () => {
    const world = await answeredWorld()
    await sendReplies(world, ...Array.from({ length: 6 }, () => plainReply))

    expect(await sendReply(world, 7)).toEqual({
      ok: false,
      error: { kind: 'CallOver', callId: 'call-1' },
    })
    expect(world.callerLines.asked).toHaveLength(6)
  })

  it('adds up the tokens of every line', async () => {
    const world = await answeredWorld()

    await sendReplies(world, plainReply, plainReply)

    expect((await storedCall(world))?.usage).toEqual({
      ...scriptedUsage,
      promptTokens: 1_200,
      cachedTokens: 600,
      completionTokens: 160,
    })
  })

  it('the first admitted reply spends the budget even if its line fails', async () => {
    const world = await answeredWorld()
    world.callerLines.failWith('RateLimited')

    await sendReply(world, 1)

    expect(await new AnswerCall(world).execute(learner)).toEqual({
      ok: false,
      error: { kind: 'CallBudgetSpent', nextAt: hoursAfterOpening(24) },
    })
  })

  it('refuses a first reply once the budget is spent', async () => {
    const world = await answeredWorld()
    await world.recordCall('other', -23)
    await world.recordCall('call-1', undefined)

    expect(await sendReply(world, 1)).toEqual({
      ok: false,
      error: { kind: 'CallBudgetSpent', nextAt: hoursAfterOpening(1) },
    })
    expect(await storedCall(world)).toMatchObject({ replyCount: 0, requestCount: 0 })
    expect(world.callerLines.asked).toEqual([])
  })

  it('a call already replied to goes on when the budget is spent', async () => {
    const world = await answeredWorld()
    await sendReply(world, 1)

    expect((await sendReply(world, 2)).ok).toBe(true)
  })

  it.each([
    ['blank', '  '],
    ['tooLong', 'a'.repeat(301)],
    ['noLetter', '10, 20?'],
    ['notLatin', 'Я иду.'],
  ])('refuses a reply that is %s and stores nothing', async (fault, reply) => {
    const world = await answeredWorld()
    const before = await storedCall(world)

    expect(await sendReply(world, 1, reply)).toEqual({
      ok: false,
      error: { kind: 'ReplyRefused', fault },
    })
    expect(await storedCall(world)).toEqual(before)
    expect(world.callerLines.asked).toEqual([])
  })

  it('admits a reply of 300 characters', async () => {
    expect((await sendReply(await answeredWorld(), 1, 'a'.repeat(300))).ok).toBe(true)
  })

  it.each([
    ['reply', { reply: 'a'.repeat(301), line: 'And then?' }],
    ['line', { reply: plainReply, line: 'a'.repeat(201) }],
  ])('refuses a conversation with a %s longer than a call allows', async (_part, exchange) => {
    const world = await answeredWorld()
    await sendReply(world, 1)

    expect(await sendReply(world, 2, plainReply, [exchange])).toEqual({
      ok: false,
      error: { kind: 'ReplyRefused', fault: 'tooLong' },
    })
  })

  it.each([
    ['blank', '  '],
    ['noLetter', '🙂'.repeat(299)],
    ['notLatin', 'Я иду.'],
  ])('refuses a conversation with an earlier reply that is %s', async (fault, reply) => {
    const world = await answeredWorld()
    await sendReply(world, 1)

    expect(await sendReply(world, 2, plainReply, [{ reply, line: 'And then?' }])).toEqual({
      ok: false,
      error: { kind: 'ReplyRefused', fault },
    })
    expect(world.callerLines.asked).toHaveLength(1)
  })

  it('refuses a call nobody answered', async () => {
    expect(await sendReply(callWorld(), 1)).toEqual({
      ok: false,
      error: { kind: 'UnknownCall', callId: 'call-1' },
    })
  })

  it("refuses another player's call as unknown", async () => {
    const world = await answeredWorld()

    const refusal = await new ReplyToCaller(world).execute({
      playerId: 'bruno',
      callId: 'call-1',
      turn: 1,
      reply: plainReply,
      exchanges: [],
    })

    expect(refusal).toEqual({ ok: false, error: { kind: 'UnknownCall', callId: 'call-1' } })
    expect(await storedCall(world)).toMatchObject({ replyCount: 0 })
  })

  it('asks the service with the reply stored and no transaction open', async () => {
    const world = await answeredWorld()
    let isOpen = false
    const unitOfWork: CallWorld['unitOfWork'] = {
      transact: async (work) => {
        isOpen = true
        const outcome = await world.unitOfWork.transact(work)
        isOpen = false
        return outcome
      },
    }
    const seen: Array<unknown> = []
    const callerLines: CallerLineService = {
      ask: async (turn) => {
        seen.push({ isOpen, replyCount: (await storedCall(world))?.replyCount })
        return world.callerLines.ask(turn)
      },
    }

    await new ReplyToCaller({ ...world, unitOfWork, callerLines }).execute({
      playerId: learner,
      callId: 'call-1',
      turn: 1,
      reply: plainReply,
      exchanges: [],
    })

    expect(seen).toEqual([{ isOpen: false, replyCount: 1 }])
  })
})

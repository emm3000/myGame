import { type Call, type CallId, type Calls, Instant, type PlayerId } from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type CallsFixture = {
  readonly calls: Calls
  readonly signUp: (playerId: PlayerId) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

const firstCallId = '00000000-0000-4000-9000-000000000001'
const secondCallId = '00000000-0000-4000-9000-000000000002'

const phraseWordIds = ['word-128', 'word-160', 'word-235']

const hoursAfterNoon = (hours: number): Instant =>
  Instant.fromEpochMilliseconds(Date.parse('2026-12-27T12:00:00Z') + hours * 3_600_000)

const answeredCallOf = (id: CallId, playerId: PlayerId): Call => ({
  id,
  playerId,
  storyId: 'the-demo-moved',
  phraseWordIds,
  saidWordIds: [],
  answeredAt: hoursAfterNoon(0),
  firstReplyAt: undefined,
  finishedAt: undefined,
  replyCount: 0,
  requestCount: 0,
  usage: undefined,
  lastFailure: undefined,
})

const repliedAt = (call: Call, firstReplyAt: Instant): Call => ({
  ...call,
  firstReplyAt,
  replyCount: 1,
  requestCount: 1,
})

const finishedCallOf = (call: Call): Call => ({
  ...call,
  saidWordIds: ['word-160', 'word-128'],
  firstReplyAt: hoursAfterNoon(1),
  finishedAt: hoursAfterNoon(2),
  replyCount: 6,
  requestCount: 7,
  usage: {
    modelId: 'openai/gpt-oss-20b',
    promptId: 'call-dana-1',
    servedModel: 'openai/gpt-oss-20b',
    promptTokens: 4_000,
    cachedTokens: 1_024,
    completionTokens: 900,
  },
  lastFailure: 'TimedOut',
})

export const callsContract = (adapter: string, arrange: () => Promise<CallsFixture>): void => {
  describe(`${adapter} as calls`, () => {
    const signedUp = async (): Promise<Calls> => {
      const { calls, signUp } = await arrange()
      await signUp(ana)
      await signUp(bruno)
      return calls
    }

    const answered = async (calls: Calls, id: CallId, playerId: PlayerId): Promise<Call> => {
      const call = answeredCallOf(id, playerId)
      await calls.recordAnswered(call)
      return call
    }

    it('finds nothing for a call nobody answered', async () => {
      const calls = await signedUp()

      expect(await calls.find(firstCallId)).toBe(undefined)
    })

    it('finds an answered call with its phrases in their order', async () => {
      const calls = await signedUp()

      const call = await answered(calls, firstCallId, ana)

      expect(await calls.find(firstCallId)).toEqual(call)
    })

    it('finds everything a finished call recorded', async () => {
      const calls = await signedUp()
      const finished = finishedCallOf(await answered(calls, firstCallId, ana))

      await calls.recordProgress(finished)

      expect(await calls.find(firstCallId)).toEqual(finished)
    })

    it('records the progress of one call alone', async () => {
      const calls = await signedUp()
      const anaCall = await answered(calls, firstCallId, ana)
      const brunoCall = await answered(calls, secondCallId, bruno)

      await calls.recordProgress(finishedCallOf(anaCall))

      expect(await calls.find(secondCallId)).toEqual(brunoCall)
    })

    it('records no progress of a call that is not stored', async () => {
      const calls = await signedUp()

      await calls.recordProgress(finishedCallOf(answeredCallOf(firstCallId, ana)))

      expect(await calls.find(firstCallId)).toBe(undefined)
    })

    it('counts a call from its first reply', async () => {
      const calls = await signedUp()
      const call = await answered(calls, firstCallId, ana)

      await calls.recordProgress(repliedAt(call, hoursAfterNoon(3)))

      expect(await calls.repliedCallsAfter(hoursAfterNoon(2))).toEqual([
        { playerId: ana, phraseWordIds, firstReplyAt: hoursAfterNoon(3) },
      ])
    })

    it('counts no call with no reply', async () => {
      const calls = await signedUp()

      await answered(calls, firstCallId, ana)

      expect(await calls.repliedCallsAfter(hoursAfterNoon(-1))).toEqual([])
    })

    it('counts no call first replied to at the instant or before it', async () => {
      const calls = await signedUp()
      await calls.recordProgress(
        repliedAt(await answered(calls, firstCallId, ana), hoursAfterNoon(1)),
      )
      await calls.recordProgress(
        repliedAt(await answered(calls, secondCallId, ana), hoursAfterNoon(2)),
      )

      expect(await calls.repliedCallsAfter(hoursAfterNoon(2))).toEqual([])
    })

    it('counts the calls of every player', async () => {
      const calls = await signedUp()
      await calls.recordProgress(
        repliedAt(await answered(calls, firstCallId, ana), hoursAfterNoon(1)),
      )
      await calls.recordProgress(
        repliedAt(await answered(calls, secondCallId, bruno), hoursAfterNoon(2)),
      )

      const counted = await calls.repliedCallsAfter(hoursAfterNoon(0))

      expect(new Set(counted.map(({ playerId }) => playerId))).toEqual(new Set([ana, bruno]))
    })

    it('asked for no phrase in a call with no reply', async () => {
      const calls = await signedUp()

      await answered(calls, firstCallId, ana)

      expect(await calls.repliedCallsBy(ana)).toEqual([])
    })

    it("reads a player's replied calls and nobody else's", async () => {
      const calls = await signedUp()
      await calls.recordProgress(
        repliedAt(await answered(calls, firstCallId, ana), hoursAfterNoon(1)),
      )
      await calls.recordProgress(
        repliedAt(await answered(calls, secondCallId, bruno), hoursAfterNoon(2)),
      )

      expect(await calls.repliedCallsBy(ana)).toEqual([
        { playerId: ana, phraseWordIds, firstReplyAt: hoursAfterNoon(1) },
      ])
    })

    it('holds at most one call with no reply for a player', async () => {
      const calls = await signedUp()
      await answered(calls, firstCallId, ana)

      const latest = await answered(calls, secondCallId, ana)

      expect([await calls.find(firstCallId), await calls.find(secondCallId)]).toEqual([
        undefined,
        latest,
      ])
    })

    it('keeps a replied call when the player answers another', async () => {
      const calls = await signedUp()
      const replied = repliedAt(await answered(calls, firstCallId, ana), hoursAfterNoon(1))
      await calls.recordProgress(replied)

      await answered(calls, secondCallId, ana)

      expect(await calls.find(firstCallId)).toEqual(replied)
    })

    it("keeps another player's call with no reply", async () => {
      const calls = await signedUp()
      const brunoCall = await answered(calls, firstCallId, bruno)

      await answered(calls, secondCallId, ana)

      expect(await calls.find(firstCallId)).toEqual(brunoCall)
    })
  })
}

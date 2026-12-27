import { assert, describe, expect, it } from 'vitest'
import { callWorld, hoursAfterOpening, learner } from '../testing/callWorld'
import { AnswerCall } from './AnswerCall'
import { ReadCallOffer } from './ReadCallOffer'

describe('AnswerCall', () => {
  it("returns the call's id, its phrases and the story's first line", async () => {
    expect(await new AnswerCall(callWorld()).execute(learner)).toEqual({
      ok: true,
      value: {
        callId: 'call-1',
        phrases: [
          { wordId: 'find out', phrase: 'find out', meaning: 'es-find out' },
          { wordId: 'come up', phrase: 'come up', meaning: 'es-come up' },
          { wordId: 'work out', phrase: 'work out', meaning: 'es-work out' },
        ],
        firstLine: 'What happened?',
      },
    })
  })

  it('stores the call with its phrases and no reply', async () => {
    const world = callWorld()

    await new AnswerCall(world).execute(learner)

    expect(await world.calls.find('call-1')).toEqual({
      id: 'call-1',
      playerId: learner,
      storyId: 'the-demo-moved',
      phraseWordIds: ['find out', 'come up', 'work out'],
      saidWordIds: [],
      answeredAt: hoursAfterOpening(0),
      firstReplyAt: undefined,
      finishedAt: undefined,
      replyCount: 0,
      requestCount: 0,
      usage: undefined,
      lastFailure: undefined,
    })
  })

  it("deletes the player's earlier call with no reply", async () => {
    const world = callWorld()
    await world.recordCall('earlier', undefined)

    await new AnswerCall(world).execute(learner)

    expect(await world.calls.find('earlier')).toBe(undefined)
  })

  it('asks for another phrase when one has come near its review since the offer', async () => {
    const world = callWorld({ firstDueInDays: 1 })
    const offer = await new ReadCallOffer(world).execute(learner)
    world.letHoursPass(20)

    const answered = await new AnswerCall(world).execute(learner)

    assert(offer.ok && answered.ok)
    expect(
      [offer.value, answered.value.phrases].map((asked) => asked.map(({ phrase }) => phrase)),
    ).toEqual([
      ['find out', 'come up', 'work out'],
      ['come up', 'work out', 'run out'],
    ])
  })

  it('refuses a learner with fewer than three phrases', async () => {
    expect(await new AnswerCall(callWorld({ heldCount: 2 })).execute(learner)).toEqual({
      ok: false,
      error: { kind: 'NotEnoughCallPhrases' },
    })
  })

  it('refuses a spent budget with the instant the next call opens', async () => {
    const world = callWorld()
    await world.recordCall('earlier', -23)

    expect(await new AnswerCall(world).execute(learner)).toEqual({
      ok: false,
      error: { kind: 'CallBudgetSpent', nextAt: hoursAfterOpening(1) },
    })
  })
})

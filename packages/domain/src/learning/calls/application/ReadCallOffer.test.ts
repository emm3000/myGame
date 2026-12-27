import { assert, describe, expect, it } from 'vitest'
import { type CallSetup, callWorld, hoursAfterOpening, learner } from '../testing/callWorld'
import { ReadCallOffer } from './ReadCallOffer'

const offerIn = (setup: CallSetup) => new ReadCallOffer(callWorld(setup)).execute(learner)

describe('ReadCallOffer', () => {
  it('offers three phrases, each with its meaning in the scaffold language', async () => {
    expect(await offerIn({ scaffold: 'es' })).toEqual({
      ok: true,
      value: [
        { wordId: 'find out', phrase: 'find out', meaning: 'es-find out' },
        { wordId: 'come up', phrase: 'come up', meaning: 'es-come up' },
        { wordId: 'work out', phrase: 'work out', meaning: 'es-work out' },
      ],
    })
  })

  it('gives each phrase its definition for a player with no scaffold', async () => {
    const offer = await offerIn({ scaffold: 'none' })

    assert(offer.ok)
    expect(offer.value.map(({ meaning }) => meaning)).toEqual([
      'the meaning of find out',
      'the meaning of come up',
      'the meaning of work out',
    ])
  })

  it('offers first the phrase no replied call asked for', async () => {
    const world = callWorld()
    await world.recordCall('earlier', -25)

    const offer = await new ReadCallOffer(world).execute(learner)

    assert(offer.ok)
    expect(offer.value.map(({ phrase }) => phrase)).toEqual(['run out', 'find out', 'come up'])
  })

  it('refuses a learner with fewer than three phrases', async () => {
    expect(await offerIn({ heldCount: 2 })).toEqual({
      ok: false,
      error: { kind: 'NotEnoughCallPhrases' },
    })
  })

  it('refuses a spent budget with the instant the next call opens', async () => {
    const world = callWorld()
    await world.recordCall('earlier', -23)

    expect(await new ReadCallOffer(world).execute(learner)).toEqual({
      ok: false,
      error: { kind: 'CallBudgetSpent', nextAt: hoursAfterOpening(1) },
    })
  })

  it('names the missing phrases before a spent budget, since no hour brings them', async () => {
    const world = callWorld({ heldCount: 2 })
    await world.recordCall('earlier', -23)

    expect(await new ReadCallOffer(world).execute(learner)).toEqual({
      ok: false,
      error: { kind: 'NotEnoughCallPhrases' },
    })
  })

  it('answers the refusal of the store', async () => {
    expect(await new ReadCallOffer(callWorld()).execute('nobody')).toEqual({
      ok: false,
      error: { kind: 'AccountNotFound', playerId: 'nobody' },
    })
  })
})

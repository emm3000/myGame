import type { Refusal } from '@mygame/domain'
import { Hono } from 'hono'
import { describe, expect, it } from 'vitest'
import { respondRefusal } from './respondRefusal'

const answerOf = async (refusal: Refusal): Promise<Response> => {
  const app = new Hono().get('/', (c) => respondRefusal(c, refusal))
  return app.request('/')
}

describe('respondRefusal', () => {
  it('answers a corrupt stored duration as an internal failure with an empty body', async () => {
    const response = await answerOf({ kind: 'NegativeDuration', seconds: -1 })

    expect(response.status).toBe(500)
    expect(await response.text()).toBe('')
  })

  it('answers a refused own sentence naming its fault', async () => {
    const response = await answerOf({ kind: 'OwnSentenceRefused', fault: 'tooLong' })

    expect(response.status).toBe(422)
    expect(await response.json()).toStrictEqual({
      kind: 'OwnSentenceRefused',
      params: { fault: 'tooLong' },
    })
  })

  it('answers a kind without fields with the kind alone', async () => {
    const response = await answerOf({ kind: 'EmailTaken' })

    expect(response.status).toBe(409)
    expect(await response.json()).toStrictEqual({ kind: 'EmailTaken' })
  })

  it('answers a refusal the wire does not name with its status and an empty body', async () => {
    const response = await answerOf({ kind: 'SignedOut' })

    expect(response.status).toBe(401)
    expect(await response.text()).toBe('')
  })
})

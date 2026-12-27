import type { CallTurn } from '@mygame/domain'
import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { AiServiceClient } from './AiServiceClient'
import { HttpCallerLineService } from './HttpCallerLineService'
import {
  type SentenceFeedbackStub,
  type StubReply,
  startSentenceFeedbackStub,
  stubToken,
} from './sentenceFeedbackStub.testSupport'

const shortWaitMilliseconds = 300

const secondTurn: CallTurn = {
  storyId: 'the-demo-moved',
  phrases: ['find out', 'come up', 'work out'],
  unsaid: ['come up', 'work out'],
  exchanges: [{ reply: "I'll find out what's missing.", line: 'How long do you need?' }],
  reply: 'Give me an hour.',
  isLast: false,
}

const lineBody = {
  line: 'An hour? The client is here at two. What do I show them?',
  modelId: 'openai/gpt-oss-20b',
  promptId: 'call-dana-1',
  servedModel: 'openai/gpt-oss-20b-0901',
  promptTokens: 612,
  cachedTokens: 384,
  completionTokens: 88,
}

const markedText = 'MARKED the client is Acme'

const answering = (status: number, body: unknown): StubReply => ({ kind: 'answer', status, body })

describe('HttpCallerLineService', () => {
  let stub: SentenceFeedbackStub
  let service: HttpCallerLineService

  beforeAll(async () => {
    stub = await startSentenceFeedbackStub()
  })

  afterAll(async () => {
    await stub.close()
  })

  beforeEach(() => {
    stub.replyWith(answering(200, lineBody))
    service = new HttpCallerLineService(
      new AiServiceClient(stub.url, stubToken, shortWaitMilliseconds),
    )
  })

  it('posts the turn to the service once, with the token as a bearer', async () => {
    const before = stub.calls.length

    await service.ask(secondTurn)

    expect(stub.calls.slice(before)).toEqual([
      {
        method: 'POST',
        path: '/call-line',
        authorization: `Bearer ${stubToken}`,
        body: {
          storyId: 'the-demo-moved',
          phrases: ['find out', 'come up', 'work out'],
          unsaid: ['come up', 'work out'],
          exchanges: [{ reply: "I'll find out what's missing.", line: 'How long do you need?' }],
          reply: 'Give me an hour.',
          isLast: false,
        },
      },
    ])
  })

  it('sends nothing of a turn but its six fields', async () => {
    const before = stub.calls.length
    const turnWithPlayer = { ...secondTurn, playerId: 'ana' }

    await service.ask(turnWithPlayer)

    expect(stub.calls.slice(before).map(({ body }) => body)).toEqual([secondTurn])
  })

  it('answers the line with the model, the prompt and the tokens it used', async () => {
    expect(await service.ask(secondTurn)).toEqual({
      ok: true,
      value: {
        line: 'An hour? The client is here at two. What do I show them?',
        usage: {
          modelId: 'openai/gpt-oss-20b',
          promptId: 'call-dana-1',
          servedModel: 'openai/gpt-oss-20b-0901',
          promptTokens: 612,
          cachedTokens: 384,
          completionTokens: 88,
        },
      },
    })
  })

  it('asks once and never retries a failed line', async () => {
    stub.replyWith(answering(503, { failure: 'RateLimited' }))
    const before = stub.calls.length

    await service.ask(secondTurn)

    expect(stub.calls.length - before).toBe(1)
  })

  it('fails a refused token as unauthorized', async () => {
    stub.replyWith(answering(401, {}))

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'Unauthorized' } })
  })

  it('fails a turn the service refuses as refused', async () => {
    stub.replyWith(answering(422, {}))

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'TurnRefused' } })
  })

  it('fails with the name the service gives in its 503', async () => {
    stub.replyWith(answering(503, { failure: 'KeyMissing' }))

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'KeyMissing' } })
  })

  it('fails another status as unexpected', async () => {
    stub.replyWith(answering(500, {}))

    expect(await service.ask(secondTurn)).toEqual({
      ok: false,
      error: { failure: 'UnexpectedStatus' },
    })
  })

  it('fails an answer with no line as off the schema', async () => {
    stub.replyWith(answering(200, { ...lineBody, line: '' }))

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'OffSchema' } })
  })

  it('fails an answer that is not JSON as off the schema', async () => {
    stub.replyWith({ kind: 'text', status: 200, text: 'An hour?' })

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'OffSchema' } })
  })

  it('answers a line of 200 characters', async () => {
    const longestLine = 'é'.repeat(200)
    stub.replyWith(answering(200, { ...lineBody, line: longestLine }))

    const answer = await service.ask(secondTurn)

    expect(answer.ok && answer.value.line).toBe(longestLine)
  })

  it('fails a line over 200 characters as too long', async () => {
    stub.replyWith(answering(200, { ...lineBody, line: 'a'.repeat(201) }))

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'LineTooLong' } })
  })

  it('fails a service that holds the turn past the wait as timed out', async () => {
    stub.replyWith({ kind: 'hold' })

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'TimedOut' } })
  })

  it('drops the request once the wait is over', async () => {
    stub.replyWith({ kind: 'hold' })
    const abandoned = stub.nextAbandonedCall()

    await service.ask(secondTurn)

    await expect(abandoned).resolves.toBeUndefined()
  })

  it.each([
    [401, 'Unauthorized'],
    [422, 'TurnRefused'],
    [500, 'UnexpectedStatus'],
  ])('names a %i by its status while its body stalls', async (status, failure) => {
    stub.replyWith({ kind: 'stall', status })

    expect(await service.ask(secondTurn)).toEqual({ ok: false, error: { failure } })
  })

  it('fails a service no one answers at as unreachable', async () => {
    const nobody = new HttpCallerLineService(
      new AiServiceClient('http://127.0.0.1:1', stubToken, 1_000),
    )

    expect(await nobody.ask(secondTurn)).toEqual({ ok: false, error: { failure: 'Unreachable' } })
  })

  it.each<[string, StubReply]>([
    ['a 401', answering(401, { failure: markedText })],
    ['a 422', answering(422, { failure: markedText })],
    ['a 503', answering(503, { failure: markedText })],
    ['a 500', answering(500, { failure: markedText })],
    ['an answer off the schema', answering(200, { line: markedText })],
    ['an answer that is not JSON', { kind: 'text', status: 200, text: markedText }],
    ['a line too long', answering(200, { ...lineBody, line: markedText.repeat(20) })],
    ['a wait too long', { kind: 'hold' }],
  ])('names no reply and no line in the failure of %s', async (_failure, reply) => {
    stub.replyWith(reply)

    const answer = await service.ask({
      ...secondTurn,
      exchanges: [{ reply: markedText, line: markedText }],
      reply: markedText,
    })

    expect(answer.ok).toBe(false)
    expect(JSON.stringify(answer)).not.toContain('MARKED')
  })
})

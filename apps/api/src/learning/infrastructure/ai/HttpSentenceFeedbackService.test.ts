import { afterAll, beforeAll, beforeEach, describe, expect, it } from 'vitest'
import { AiServiceClient } from './AiServiceClient'
import { HttpSentenceFeedbackService } from './HttpSentenceFeedbackService'
import {
  naturalReply,
  type SentenceFeedbackStub,
  startSentenceFeedbackStub,
  stubToken,
} from './sentenceFeedbackStub.testSupport'

const shortWaitMilliseconds = 300

describe('HttpSentenceFeedbackService', () => {
  let stub: SentenceFeedbackStub
  let service: HttpSentenceFeedbackService

  beforeAll(async () => {
    stub = await startSentenceFeedbackStub()
  })

  afterAll(async () => {
    await stub.close()
  })

  beforeEach(() => {
    stub.replyWith(naturalReply)
    service = new HttpSentenceFeedbackService(
      new AiServiceClient(stub.url, stubToken, shortWaitMilliseconds),
    )
  })

  it('posts the sentence alone to the service, with the token as a bearer', async () => {
    const before = stub.calls.length

    await service.ask('I go home.')

    expect(stub.calls.slice(before)).toEqual([
      {
        method: 'POST',
        path: '/sentence-feedback',
        authorization: `Bearer ${stubToken}`,
        body: { sentence: 'I go home.' },
      },
    ])
  })

  it('reads a natural answer with the model, the prompt and the tokens it used', async () => {
    expect(await service.ask('I go home.')).toEqual({
      ok: true,
      value: {
        feedback: { kind: 'natural' },
        modelId: 'openai/gpt-oss-120b',
        promptId: 'sentence-feedback-1',
        servedModel: 'openai/gpt-oss-120b',
        promptTokens: 380,
        cachedTokens: 256,
        completionTokens: 64,
      },
    })
  })

  it('reads a corrected answer with its correction', async () => {
    stub.replyWith({
      kind: 'answer',
      status: 200,
      body: {
        kind: 'corrected',
        correction: 'I am going home.',
        modelId: 'm',
        promptId: 'p',
        servedModel: 'm',
        promptTokens: 1,
        cachedTokens: 0,
        completionTokens: 1,
      },
    })

    const answer = await service.ask('I going home.')

    expect(answer.ok && answer.value.feedback).toEqual({
      kind: 'corrected',
      correction: 'I am going home.',
    })
  })

  it('fails a corrected answer that carries no correction as off the schema', async () => {
    stub.replyWith({
      kind: 'answer',
      status: 200,
      body: {
        ...(naturalReply.kind === 'answer' ? (naturalReply.body as object) : {}),
        kind: 'corrected',
      },
    })

    expect(await service.ask('I going home.')).toEqual({
      ok: false,
      error: { failure: 'OffSchema' },
    })
  })

  it('fails with the member the service names in its 503', async () => {
    stub.replyWith({ kind: 'answer', status: 503, body: { failure: 'KeyMissing' } })

    expect(await service.ask('I go home.')).toEqual({ ok: false, error: { failure: 'KeyMissing' } })
  })

  it('fails a 503 that names no member as unavailable', async () => {
    stub.replyWith({ kind: 'answer', status: 503, body: { failure: 'a long story' } })

    expect(await service.ask('I go home.')).toEqual({
      ok: false,
      error: { failure: 'Unavailable' },
    })
  })

  it('fails an answer that is not JSON as off the schema', async () => {
    stub.replyWith({ kind: 'text', status: 200, text: '<html>' })

    expect(await service.ask('I go home.')).toEqual({ ok: false, error: { failure: 'OffSchema' } })
  })

  it('fails a 503 that is not JSON as unavailable', async () => {
    stub.replyWith({ kind: 'text', status: 503, text: '<html>' })

    expect(await service.ask('I go home.')).toEqual({
      ok: false,
      error: { failure: 'Unavailable' },
    })
  })

  it('fails a refused token as unauthorized', async () => {
    stub.replyWith({ kind: 'answer', status: 401, body: {} })

    expect(await service.ask('I go home.')).toEqual({
      ok: false,
      error: { failure: 'Unauthorized' },
    })
  })

  it('fails a sentence the service refuses as refused', async () => {
    stub.replyWith({ kind: 'answer', status: 422, body: {} })

    expect(await service.ask('I go home.')).toEqual({
      ok: false,
      error: { failure: 'SentenceRefused' },
    })
  })

  it('fails another status as unexpected', async () => {
    stub.replyWith({ kind: 'answer', status: 500, body: {} })

    expect(await service.ask('I go home.')).toEqual({
      ok: false,
      error: { failure: 'UnexpectedStatus' },
    })
  })

  it('fails a service that holds the request past the wait as timed out', async () => {
    stub.replyWith({ kind: 'hold' })

    expect(await service.ask('I go home.')).toEqual({ ok: false, error: { failure: 'TimedOut' } })
  })

  it('fails a service no one answers at as unreachable', async () => {
    const nobody = new HttpSentenceFeedbackService(
      new AiServiceClient('http://127.0.0.1:1', stubToken, 1_000),
    )

    expect(await nobody.ask('I go home.')).toEqual({ ok: false, error: { failure: 'Unreachable' } })
  })
})

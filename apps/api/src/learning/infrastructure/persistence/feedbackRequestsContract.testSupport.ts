import {
  type FeedbackAnswer,
  type FeedbackRequest,
  type FeedbackRequests,
  Instant,
  type PlayerId,
} from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type FeedbackRequestsFixture = {
  readonly requests: FeedbackRequests
  readonly signUp: (playerId: PlayerId) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

const hoursAfterNoon = (hours: number): Instant =>
  Instant.fromEpochMilliseconds(Date.parse('2026-12-04T12:00:00Z') + hours * 3_600_000)

const requestOf = (index: number, playerId: PlayerId, askedAt: Instant): FeedbackRequest => ({
  id: `00000000-0000-4000-9000-00000000000${index}`,
  playerId,
  wordId: 'home',
  sentence: 'I go home.',
  reading: 'i go home .',
  askedAt,
})

const answerOf = (feedback: FeedbackAnswer['feedback']): FeedbackAnswer => ({
  feedback,
  modelId: 'openai/gpt-oss-120b',
  promptId: 'sentence-feedback-1',
  servedModel: 'openai/gpt-oss-120b',
  promptTokens: 400,
  cachedTokens: 0,
  completionTokens: 80,
})

export const feedbackRequestsContract = (
  adapter: string,
  arrange: () => Promise<FeedbackRequestsFixture>,
): void => {
  describe(`${adapter} as feedback requests`, () => {
    const signedUp = async (): Promise<FeedbackRequests> => {
      const { requests, signUp } = await arrange()
      await signUp(ana)
      await signUp(bruno)
      return requests
    }

    it('answers nothing for a reading no request asked', async () => {
      const requests = await signedUp()

      expect(await requests.answerFor('i go home .')).toBe(undefined)
    })

    it('answers the correction a request ended with', async () => {
      const requests = await signedUp()
      await requests.record(requestOf(1, ana, hoursAfterNoon(0)))
      const corrected = { kind: 'corrected', correction: 'I am going home.' } as const

      await requests.recordEnd(requestOf(1, ana, hoursAfterNoon(0)).id, {
        kind: 'answered',
        answer: answerOf(corrected),
      })

      expect(await requests.answerFor('i go home .')).toEqual(corrected)
    })

    it('answers a natural end with no correction', async () => {
      const requests = await signedUp()
      await requests.record(requestOf(1, ana, hoursAfterNoon(0)))

      await requests.recordEnd(requestOf(1, ana, hoursAfterNoon(0)).id, {
        kind: 'answered',
        answer: answerOf({ kind: 'natural' }),
      })

      expect(await requests.answerFor('i go home .')).toEqual({ kind: 'natural' })
    })

    it('answers nothing for a request that failed', async () => {
      const requests = await signedUp()
      await requests.record(requestOf(1, ana, hoursAfterNoon(0)))

      await requests.recordEnd(requestOf(1, ana, hoursAfterNoon(0)).id, {
        kind: 'failed',
        failure: 'Unreachable',
      })

      expect(await requests.answerFor('i go home .')).toBe(undefined)
    })

    it('answers nothing for a request with no end yet', async () => {
      const requests = await signedUp()

      await requests.record(requestOf(1, ana, hoursAfterNoon(0)))

      expect(await requests.answerFor('i go home .')).toBe(undefined)
    })

    it('keeps the first end a request was given', async () => {
      const requests = await signedUp()
      await requests.record(requestOf(1, ana, hoursAfterNoon(0)))
      await requests.recordEnd(requestOf(1, ana, hoursAfterNoon(0)).id, {
        kind: 'failed',
        failure: 'TimedOut',
      })

      await requests.recordEnd(requestOf(1, ana, hoursAfterNoon(0)).id, {
        kind: 'answered',
        answer: answerOf({ kind: 'natural' }),
      })

      expect(await requests.answerFor('i go home .')).toBe(undefined)
    })

    it('counts every player request asked after an instant, whatever its end', async () => {
      const requests = await signedUp()
      await requests.record(requestOf(1, ana, hoursAfterNoon(1)))
      await requests.record(requestOf(2, bruno, hoursAfterNoon(2)))
      await requests.recordEnd(requestOf(2, bruno, hoursAfterNoon(2)).id, {
        kind: 'failed',
        failure: 'ModelGone',
      })

      expect(await requests.requestsAfter(hoursAfterNoon(0))).toEqual([
        { playerId: ana, askedAt: hoursAfterNoon(1) },
        { playerId: bruno, askedAt: hoursAfterNoon(2) },
      ])
    })

    it('counts no request asked at the instant or before it', async () => {
      const requests = await signedUp()
      await requests.record(requestOf(1, ana, hoursAfterNoon(-1)))
      await requests.record(requestOf(2, ana, hoursAfterNoon(0)))

      expect(await requests.requestsAfter(hoursAfterNoon(0))).toEqual([])
    })
  })
}

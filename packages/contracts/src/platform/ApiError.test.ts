import { describe, expect, it } from 'vitest'
import { ApiErrorSchema } from '../index'

describe('ApiErrorSchema', () => {
  it('parses a kind without fields as the kind alone', () => {
    const reviewNotDue = { kind: 'ReviewNotDue' }

    expect(ApiErrorSchema.parse(reviewNotDue)).toEqual(reviewNotDue)
  })

  it('rejects a message on the wire', () => {
    const notDue = { kind: 'ReviewNotDue', message: 'Ese repaso todavía no toca.' }

    expect(ApiErrorSchema.safeParse(notDue).success).toBe(false)
  })

  it('rejects params on a kind without fields', () => {
    const notDue = { kind: 'ReviewNotDue', params: { cap: 3 } }

    expect(ApiErrorSchema.safeParse(notDue).success).toBe(false)
  })

  it('rejects an unknown kind', () => {
    expect(ApiErrorSchema.safeParse({ kind: 'QueueBusy' }).success).toBe(false)
  })

  it('parses a spent feedback budget with the instant the next check opens', () => {
    const spent = { kind: 'FeedbackBudgetSpent', params: { nextAt: '2026-12-05T11:00:00.000Z' } }

    expect(ApiErrorSchema.parse(spent)).toEqual(spent)
  })

  it('rejects a spent feedback budget with no instant', () => {
    expect(ApiErrorSchema.safeParse({ kind: 'FeedbackBudgetSpent' }).success).toBe(false)
  })

  it('parses a spent call budget with the instant the next call opens', () => {
    const spent = { kind: 'CallBudgetSpent', params: { nextAt: '2026-12-28T11:00:00.000Z' } }

    expect(ApiErrorSchema.parse(spent)).toEqual(spent)
  })

  it('rejects a spent call budget with no instant', () => {
    expect(ApiErrorSchema.safeParse({ kind: 'CallBudgetSpent' }).success).toBe(false)
  })

  it('parses too few call phrases as the kind alone', () => {
    const tooFew = { kind: 'NotEnoughCallPhrases' }

    expect(ApiErrorSchema.parse(tooFew)).toEqual(tooFew)
  })

  it('parses a refused own sentence with its fault', () => {
    const refused = { kind: 'OwnSentenceRefused', params: { fault: 'notLatin' } }

    expect(ApiErrorSchema.parse(refused)).toEqual(refused)
  })

  it('rejects a refused own sentence with a fault code does not name', () => {
    const refused = { kind: 'OwnSentenceRefused', params: { fault: 'rude' } }

    expect(ApiErrorSchema.safeParse(refused).success).toBe(false)
  })

  it('parses sentence feedback unavailable as the kind alone, whatever failed', () => {
    const unavailable = { kind: 'SentenceFeedbackUnavailable' }

    expect(ApiErrorSchema.parse(unavailable)).toEqual(unavailable)
  })

  it.each(['UnknownCall', 'CallOver'])('parses %s as the kind alone', (kind) => {
    expect(ApiErrorSchema.parse({ kind })).toEqual({ kind })
  })

  it('parses a refused reply with its fault', () => {
    const refused = { kind: 'ReplyRefused', params: { fault: 'outOfTurn' } }

    expect(ApiErrorSchema.parse(refused)).toEqual(refused)
  })

  it('parses a line that never came with the resends left and the phrases said', () => {
    const unavailable = {
      kind: 'CallUnavailable',
      params: { resendsLeft: 0, saidWordIds: ['word-128'] },
    }

    expect(ApiErrorSchema.parse(unavailable)).toEqual(unavailable)
  })

  it.each([
    ['count of resends', { saidWordIds: [] }],
    ['phrases said', { resendsLeft: 1 }],
  ])('rejects a line that never came with no %s', (_missing, params) => {
    expect(ApiErrorSchema.safeParse({ kind: 'CallUnavailable', params }).success).toBe(false)
  })
})

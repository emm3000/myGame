import { assert, describe, expect, it } from 'vitest'
import { inMemoryAccounts } from '#account/testing/inMemoryAccounts'
import type { FailureSink } from '#platform/domain/FailureSink'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { sequentialIds } from '#platform/testing/sequentialIds'
import { Instant } from '#time/Instant'
import { inMemoryLessons } from '../../curriculum/testing/inMemoryLessons'
import { lessonOne } from '../../curriculum/testing/lessonOne'
import type { FeedbackAnswer } from '../domain/FeedbackAnswer'
import type { SentenceFeedbackService } from '../domain/SentenceFeedbackService'
import { MemoryFeedbackRequests } from '../testing/MemoryFeedbackRequests'
import {
  answeringService,
  failingService,
  type ScriptedFeedbackService,
} from '../testing/scriptedFeedbackService'
import { AskSentenceFeedback } from './AskSentenceFeedback'

const now = Instant.fromEpochMilliseconds(Date.parse('2026-12-04T12:00:00Z'))
const hoursBefore = (hours: number): Instant =>
  Instant.fromEpochMilliseconds(now.epochMilliseconds - hours * 3_600_000)

const writer = 'player-1'
const otherPlayer = 'player-2'
const lessonWord = 'home'
const otherLessonWord = 'school'

const correctedAnswer: FeedbackAnswer = {
  feedback: { kind: 'corrected', correction: 'I study English on Mondays.' },
  modelId: 'openai/gpt-oss-120b',
  promptId: 'sentence-feedback-1',
  servedModel: 'openai/gpt-oss-120b',
  promptTokens: 410,
  cachedTokens: 256,
  completionTokens: 90,
}

type Fixture = {
  readonly ask: AskSentenceFeedback
  readonly requests: MemoryFeedbackRequests
  readonly failures: ReadonlyArray<string>
}

const fixtureWith = (
  service: SentenceFeedbackService,
  requests = new MemoryFeedbackRequests(),
): Fixture => {
  const failures: Array<string> = []
  const failureSink: FailureSink = { write: (line) => failures.push(line) }
  const ask = new AskSentenceFeedback({
    clock: { now: () => now },
    ids: sequentialIds('request'),
    lessons: {
      ...inMemoryLessons([lessonOne], []),
      feedbackBudget: () => ({ requestsPerPlayer: 20, requestsPerGame: 30 }),
    },
    unitOfWork: inMemoryUnitOfWork({ accounts: inMemoryAccounts(), feedbackRequests: requests }),
    feedbackRequests: requests,
    sentenceFeedback: service,
    failureSink,
  })
  return { ask, requests, failures }
}

const recordAsked = async (
  requests: MemoryFeedbackRequests,
  playerId: string,
  askedAt: ReadonlyArray<Instant>,
): Promise<void> => {
  for (const [index, at] of askedAt.entries()) {
    await requests.record({
      id: `${playerId}-earlier-${index}`,
      playerId,
      wordId: lessonWord,
      sentence: `Earlier sentence ${index}.`,
      reading: `earlier sentence ${index} .`,
      askedAt: at,
    })
  }
}

const hoursAgo = (count: number, firstHoursAgo: number): ReadonlyArray<Instant> =>
  Array.from({ length: count }, (_, index) => hoursBefore(firstHoursAgo - index * 0.5))

const askOwn = (
  ask: AskSentenceFeedback,
  sentence: string,
  playerId = writer,
  wordId = lessonWord,
) => ask.execute({ playerId, wordId, sentence })

describe('AskSentenceFeedback', () => {
  it('answers an own sentence with the kind and the correction the service gave', async () => {
    const { ask } = fixtureWith(answeringService(correctedAnswer))

    const answer = await askOwn(ask, 'I study English on Monday.')

    assert(answer.ok)
    expect(answer.value).toEqual({ kind: 'corrected', correction: 'I study English on Mondays.' })
  })

  it('sends the service the sentence alone, as the player wrote it', async () => {
    const service = answeringService(correctedAnswer)
    const { ask } = fixtureWith(service)

    await askOwn(ask, '  I study English on Monday.')

    expect(service.asked).toEqual(['  I study English on Monday.'])
  })

  it('stores the answer with the model, the prompt and the tokens it used', async () => {
    const { ask, requests } = fixtureWith(answeringService(correctedAnswer))

    await askOwn(ask, 'I study English on Monday.')

    expect(requests.ends()).toEqual([{ kind: 'answered', answer: correctedAnswer }])
  })

  describe('refusing what code can, before anything is counted or sent', () => {
    const refusalOf = async (sentence: string, wordId = lessonWord) => {
      const service = answeringService(correctedAnswer)
      const { ask, requests } = fixtureWith(service)
      const answer = await askOwn(ask, sentence, writer, wordId)
      assert(!answer.ok)
      return { error: answer.error, asked: service.asked, ends: requests.ends() }
    }

    it('refuses a blank sentence, even one over 200 characters', async () => {
      expect(await refusalOf(' '.repeat(201))).toEqual({
        error: { kind: 'OwnSentenceRefused', fault: 'blank' },
        asked: [],
        ends: [],
      })
    })

    it('refuses a sentence over 200 characters, even one with no letter', async () => {
      const refused = await refusalOf('1'.repeat(201))
      expect(refused.error).toEqual({ kind: 'OwnSentenceRefused', fault: 'tooLong' })
    })

    it('admits a sentence of 200 characters', async () => {
      const { ask } = fixtureWith(answeringService(correctedAnswer))
      const answer = await askOwn(ask, `${'a'.repeat(199)}.`)
      expect(answer.ok).toBe(true)
    })

    it('refuses a sentence with no letter, even one in a script other than Latin', async () => {
      const refused = await refusalOf('123 ?!')
      expect(refused.error).toEqual({ kind: 'OwnSentenceRefused', fault: 'noLetter' })
    })

    it('refuses a sentence with a letter outside the Latin script, before the word is read', async () => {
      const refused = await refusalOf('I like 寿司.', 'no-such-word')
      expect(refused.error).toEqual({ kind: 'OwnSentenceRefused', fault: 'notLatin' })
    })

    it('admits an accented Latin letter', async () => {
      const { ask } = fixtureWith(answeringService(correctedAnswer))
      const answer = await askOwn(ask, 'Me gusta el café.')
      expect(answer.ok).toBe(true)
    })

    it('refuses a word the lexicon does not hold', async () => {
      expect(await refusalOf('I study English.', 'no-such-word')).toEqual({
        error: { kind: 'UnknownWord', wordId: 'no-such-word' },
        asked: [],
        ends: [],
      })
    })
  })

  describe('serving a stored answer by the sentence reading', () => {
    const answeredOnce = async (service: ScriptedFeedbackService) => {
      const requests = new MemoryFeedbackRequests()
      await fixtureWith(answeringService(correctedAnswer), requests).ask.execute({
        playerId: otherPlayer,
        wordId: otherLessonWord,
        sentence: 'I study English on Monday.',
      })
      return { ...fixtureWith(service, requests), service }
    }

    it('serves the stored answer to a sentence that reads the same, for another player and word', async () => {
      const { ask } = await answeredOnce(answeringService(correctedAnswer))

      const answer = await askOwn(ask, 'i study english on monday .')

      assert(answer.ok)
      expect(answer.value).toEqual(correctedAnswer.feedback)
    })

    it('sends nothing for a stored answer', async () => {
      const { ask, service } = await answeredOnce(answeringService(correctedAnswer))

      await askOwn(ask, 'i study english on monday .')

      expect(service.asked).toEqual([])
    })

    it('counts nothing for a stored answer', async () => {
      const { ask, requests } = await answeredOnce(answeringService(correctedAnswer))

      await askOwn(ask, 'i study english on monday .')

      expect(await requests.requestsAfter(hoursBefore(24))).toHaveLength(1)
    })

    it('serves the stored answer while the service is down', async () => {
      const { ask } = await answeredOnce(failingService('Unreachable'))

      const answer = await askOwn(ask, 'I study English on Monday.')

      expect(answer.ok).toBe(true)
    })

    it('serves the stored answer with the budget spent', async () => {
      const { ask, requests } = await answeredOnce(answeringService(correctedAnswer))
      await recordAsked(requests, writer, hoursAgo(20, 12))

      const answer = await askOwn(ask, 'I study English on Monday.')

      expect(answer.ok).toBe(true)
    })

    it('never reuses a request that failed', async () => {
      const requests = new MemoryFeedbackRequests()
      await fixtureWith(failingService('ModelGone'), requests).ask.execute({
        playerId: otherPlayer,
        wordId: lessonWord,
        sentence: 'I study English on Monday.',
      })
      const service = answeringService(correctedAnswer)

      await askOwn(fixtureWith(service, requests).ask, 'I study English on Monday.')

      expect(service.asked).toEqual(['I study English on Monday.'])
    })

    it('never reuses a request with no end yet', async () => {
      const requests = new MemoryFeedbackRequests()
      await requests.record({
        id: 'unfinished',
        playerId: otherPlayer,
        wordId: lessonWord,
        sentence: 'I study English on Monday.',
        reading: 'i study english on monday .',
        askedAt: hoursBefore(1),
      })
      const service = answeringService(correctedAnswer)

      await askOwn(fixtureWith(service, requests).ask, 'I study English on Monday.')

      expect(service.asked).toEqual(['I study English on Monday.'])
    })
  })

  describe('counting the feedback budget', () => {
    it('refuses the player 21st request in 24 hours until the oldest leaves them', async () => {
      const requests = new MemoryFeedbackRequests()
      await recordAsked(requests, writer, hoursAgo(20, 23))
      const service = answeringService(correctedAnswer)

      const answer = await askOwn(fixtureWith(service, requests).ask, 'I study English.')

      assert(!answer.ok)
      expect(answer.error).toEqual({ kind: 'FeedbackBudgetSpent', nextAt: hoursBefore(-1) })
    })

    it('sends nothing with the budget spent', async () => {
      const requests = new MemoryFeedbackRequests()
      await recordAsked(requests, writer, hoursAgo(20, 23))
      const service = answeringService(correctedAnswer)

      await askOwn(fixtureWith(service, requests).ask, 'I study English.')

      expect(service.asked).toEqual([])
    })

    it('refuses the game 31st request in 24 hours, whoever asked the others', async () => {
      const requests = new MemoryFeedbackRequests()
      await recordAsked(requests, otherPlayer, hoursAgo(30, 20))

      const answer = await askOwn(
        fixtureWith(answeringService(correctedAnswer), requests).ask,
        'I study English.',
      )

      assert(!answer.ok)
      expect(answer.error).toEqual({ kind: 'FeedbackBudgetSpent', nextAt: hoursBefore(-4) })
    })

    it('refuses until both counts reopen when the player and the game are both spent', async () => {
      const requests = new MemoryFeedbackRequests()
      await recordAsked(requests, otherPlayer, hoursAgo(10, 23))
      await recordAsked(requests, writer, hoursAgo(20, 20))

      const answer = await askOwn(
        fixtureWith(answeringService(correctedAnswer), requests).ask,
        'I study English.',
      )

      assert(!answer.ok)
      expect(answer.error).toEqual({ kind: 'FeedbackBudgetSpent', nextAt: hoursBefore(-4) })
    })

    it('stops counting a request 24 hours after it was asked', async () => {
      const requests = new MemoryFeedbackRequests()
      await recordAsked(requests, writer, [hoursBefore(24), ...hoursAgo(19, 23)])

      const answer = await askOwn(
        fixtureWith(answeringService(correctedAnswer), requests).ask,
        'I study English.',
      )

      expect(answer.ok).toBe(true)
    })

    it('counts a request that failed', async () => {
      const requests = new MemoryFeedbackRequests()
      await recordAsked(requests, writer, hoursAgo(19, 23))
      const failing = fixtureWith(failingService('RateLimited'), requests)
      await askOwn(failing.ask, 'I study English.')

      const answer = await askOwn(
        fixtureWith(answeringService(correctedAnswer), requests).ask,
        'I study English again.',
      )

      assert(!answer.ok)
      expect(answer.error.kind).toBe('FeedbackBudgetSpent')
    })
  })

  describe('when the service fails', () => {
    it('refuses with SentenceFeedbackUnavailable', async () => {
      const { ask } = fixtureWith(failingService('KeyMissing'))

      const answer = await askOwn(ask, 'I study English.')

      assert(!answer.ok)
      expect(answer.error).toEqual({ kind: 'SentenceFeedbackUnavailable' })
    })

    it('records the failure as the request end', async () => {
      const { ask, requests } = fixtureWith(failingService('KeyMissing'))

      await askOwn(ask, 'I study English.')

      expect(requests.ends()).toEqual([{ kind: 'failed', failure: 'KeyMissing' }])
    })

    it('logs the failure by its member name', async () => {
      const { ask, failures } = fixtureWith(failingService('KeyMissing'))

      await askOwn(ask, 'I study English.')

      expect(failures).toEqual(['sentence feedback failed: KeyMissing'])
    })
  })
})

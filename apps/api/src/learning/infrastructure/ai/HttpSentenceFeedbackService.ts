import {
  err,
  type FeedbackAnswer,
  ok,
  type Result,
  type SentenceFeedbackService,
  type ServiceFailure,
} from '@mygame/domain'
import { z } from 'zod'

const TokenCountSchema = z.number().int().nonnegative()

const ServiceAnswerSchema = z.object({
  kind: z.enum(['natural', 'corrected', 'unclear']),
  correction: z.string().min(1).nullable(),
  modelId: z.string().min(1),
  promptId: z.string().min(1),
  servedModel: z.string().min(1),
  promptTokens: TokenCountSchema,
  cachedTokens: TokenCountSchema,
  completionTokens: TokenCountSchema,
})

const ServiceFailureSchema = z.object({ failure: z.string().regex(/^[A-Za-z]{1,64}$/) })

type ServiceAnswer = z.infer<typeof ServiceAnswerSchema>

const failed = (failure: string): Result<never, ServiceFailure> => err({ failure })

const feedbackOf = ({
  kind,
  correction,
}: ServiceAnswer): FeedbackAnswer['feedback'] | undefined => {
  if (kind === 'corrected') {
    return correction === null ? undefined : { kind, correction }
  }
  return correction === null ? { kind } : undefined
}

const answerFrom = (body: unknown): Result<FeedbackAnswer, ServiceFailure> => {
  const parsed = ServiceAnswerSchema.safeParse(body)
  if (!parsed.success) {
    return failed('OffSchema')
  }
  const feedback = feedbackOf(parsed.data)
  if (feedback === undefined) {
    return failed('OffSchema')
  }
  const { kind: _kind, correction: _correction, ...usage } = parsed.data
  return ok({ feedback, ...usage })
}

const failureFrom = (body: unknown): Result<never, ServiceFailure> => {
  const parsed = ServiceFailureSchema.safeParse(body)
  return failed(parsed.success ? parsed.data.failure : 'Unavailable')
}

const failureOfStatus = (status: number): string => {
  switch (status) {
    case 401:
      return 'Unauthorized'
    case 422:
      return 'SentenceRefused'
    default:
      return 'UnexpectedStatus'
  }
}

const isTimeout = (error: unknown): boolean =>
  error instanceof DOMException && error.name === 'TimeoutError'

export class HttpSentenceFeedbackService implements SentenceFeedbackService {
  constructor(
    private readonly serviceUrl: string,
    private readonly token: string,
    private readonly waitMilliseconds: number,
  ) {}

  async ask(sentence: string): Promise<Result<FeedbackAnswer, ServiceFailure>> {
    try {
      const response = await fetch(new URL('/sentence-feedback', this.serviceUrl), {
        method: 'POST',
        headers: {
          authorization: `Bearer ${this.token}`,
          'content-type': 'application/json',
        },
        body: JSON.stringify({ sentence }),
        signal: AbortSignal.timeout(this.waitMilliseconds),
      })
      if (response.status === 200) {
        return answerFrom(await response.json())
      }
      if (response.status === 503) {
        return failureFrom(await response.json())
      }
      return failed(failureOfStatus(response.status))
    } catch (error) {
      return failed(isTimeout(error) ? 'TimedOut' : 'Unreachable')
    }
  }
}

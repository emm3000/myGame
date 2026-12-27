import {
  err,
  type FeedbackAnswer,
  ok,
  type Result,
  type SentenceFeedbackService,
  type ServiceFailure,
} from '@mygame/domain'
import { z } from 'zod'
import type { AiServiceClient } from './AiServiceClient'
import { serviceUsageShape } from './serviceUsageShape'

const ServiceAnswerSchema = z.object({
  kind: z.enum(['natural', 'corrected', 'unclear']),
  correction: z.string().min(1).nullable(),
  ...serviceUsageShape,
})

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

export class HttpSentenceFeedbackService implements SentenceFeedbackService {
  constructor(private readonly aiService: AiServiceClient) {}

  async ask(sentence: string): Promise<Result<FeedbackAnswer, ServiceFailure>> {
    const answer = await this.aiService.post('/sentence-feedback', { sentence }, 'SentenceRefused')
    return answer.ok ? answerFrom(answer.value) : answer
  }
}

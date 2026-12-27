import {
  type CallerLine,
  type CallerLineService,
  type CallTurn,
  err,
  ok,
  type Result,
  type ServiceFailure,
} from '@mygame/domain'
import { z } from 'zod'
import type { AiServiceClient } from './AiServiceClient'
import { serviceUsageShape } from './serviceUsageShape'

const LINE_MAX_CHARACTERS = 200

const ServiceLineSchema = z.object({ line: z.string().min(1), ...serviceUsageShape })

const callerLineFrom = (body: unknown): Result<CallerLine, ServiceFailure> => {
  const parsed = ServiceLineSchema.safeParse(body)
  if (!parsed.success) {
    return err({ failure: 'OffSchema' })
  }
  const { line, ...usage } = parsed.data
  return [...line].length > LINE_MAX_CHARACTERS
    ? err({ failure: 'LineTooLong' })
    : ok({ line, usage })
}

export class HttpCallerLineService implements CallerLineService {
  constructor(private readonly aiService: AiServiceClient) {}

  async ask({
    storyId,
    phrases,
    unsaid,
    exchanges,
    reply,
    isLast,
  }: CallTurn): Promise<Result<CallerLine, ServiceFailure>> {
    const body = { storyId, phrases, unsaid, exchanges, reply, isLast }
    const answer = await this.aiService.post('/call-line', body, 'TurnRefused')
    return answer.ok ? callerLineFrom(answer.value) : answer
  }
}

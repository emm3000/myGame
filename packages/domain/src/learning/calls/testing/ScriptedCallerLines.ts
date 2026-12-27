import { err, ok, type Result } from '#Result'
import type { ServiceFailure } from '../../feedback/domain/SentenceFeedbackService'
import type { CallUsage } from '../domain/Call'
import type { CallerLine } from '../domain/CallerLine'
import type { CallerLineService } from '../domain/CallerLineService'
import type { CallTurn } from '../domain/CallTurn'

export const scriptedUsage: CallUsage = {
  modelId: 'openai/gpt-oss-20b',
  promptId: 'call-dana-1',
  servedModel: 'openai/gpt-oss-20b-0901',
  promptTokens: 600,
  cachedTokens: 300,
  completionTokens: 80,
}

export class ScriptedCallerLines implements CallerLineService {
  private readonly turns: Array<CallTurn> = []
  private answer: Result<CallerLine, ServiceFailure> = ok({
    line: 'And then?',
    usage: scriptedUsage,
  })

  get asked(): ReadonlyArray<CallTurn> {
    return this.turns
  }

  answerWith(line: string): void {
    this.answer = ok({ line, usage: scriptedUsage })
  }

  failWith(failure: string): void {
    this.answer = err({ failure })
  }

  async ask(turn: CallTurn): Promise<Result<CallerLine, ServiceFailure>> {
    this.turns.push(turn)
    return this.answer
  }
}

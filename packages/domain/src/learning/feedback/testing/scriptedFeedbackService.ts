import { err, ok } from '#Result'
import type { FeedbackAnswer } from '../domain/FeedbackAnswer'
import type { SentenceFeedbackService } from '../domain/SentenceFeedbackService'

export type ScriptedFeedbackService = SentenceFeedbackService & {
  readonly asked: ReadonlyArray<string>
}

export const answeringService = (answer: FeedbackAnswer): ScriptedFeedbackService => {
  const asked: Array<string> = []
  return {
    asked,
    ask: async (sentence) => {
      asked.push(sentence)
      return ok(answer)
    },
  }
}

export const failingService = (failure: string): ScriptedFeedbackService => {
  const asked: Array<string> = []
  return {
    asked,
    ask: async (sentence) => {
      asked.push(sentence)
      return err({ failure })
    },
  }
}

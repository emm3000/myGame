import { z } from 'zod'

export const SentenceFeedbackRequestSchema = z.strictObject({
  wordId: z.string().min(1),
  sentence: z.string(),
})

export type SentenceFeedbackRequest = z.infer<typeof SentenceFeedbackRequestSchema>

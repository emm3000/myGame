import { z } from 'zod'

export const SentenceGradeRequestSchema = z.strictObject({
  grade: z.enum(['close', 'missed']),
})

export type SentenceGradeRequest = z.infer<typeof SentenceGradeRequestSchema>

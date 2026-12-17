import { z } from 'zod'
import { DurationSecondsSchema, WholeCountSchema } from '../platform/Wire'

export const CurriculumContentSchema = z.strictObject({
  chromeLessonCount: WholeCountSchema,
  lessonIds: z.array(z.string().min(1)).min(1),
  keepGoing: z.strictObject({
    wordsPerRead: WholeCountSchema.positive(),
    secondsBeforeDue: DurationSecondsSchema.positive(),
  }),
  keptSecondsBeforeDue: DurationSecondsSchema.positive(),
  wordsToWorkOn: z.strictObject({
    misses: WholeCountSchema.positive(),
    lastReviews: WholeCountSchema.positive(),
    wordsPerRead: WholeCountSchema.positive(),
  }),
  feedbackBudget: z.strictObject({
    requestsPerPlayer: WholeCountSchema.positive(),
    requestsPerGame: WholeCountSchema.positive(),
  }),
})

export type CurriculumContent = z.infer<typeof CurriculumContentSchema>

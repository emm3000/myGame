import { z } from 'zod'
import { DurationSecondsSchema, WholeCountSchema } from '../platform/Wire'

const WordsToWorkOnSchema = z
  .strictObject({
    misses: WholeCountSchema.positive(),
    lastReviews: WholeCountSchema.positive(),
    wordsPerRead: WholeCountSchema.positive(),
  })
  .refine(({ misses, lastReviews }) => misses <= lastReviews, {
    error: 'A word to work on has at most as many misses as the last reviews they are counted in',
    path: ['misses'],
  })

export const CurriculumContentSchema = z.strictObject({
  chromeLessonCount: WholeCountSchema,
  lessonIds: z.array(z.string().min(1)).min(1),
  keepGoing: z.strictObject({
    wordsPerRead: WholeCountSchema.positive(),
    secondsBeforeDue: DurationSecondsSchema.positive(),
  }),
  keptSecondsBeforeDue: DurationSecondsSchema.positive(),
  wordsToWorkOn: WordsToWorkOnSchema,
  feedbackBudget: z.strictObject({
    requestsPerPlayer: WholeCountSchema.positive(),
    requestsPerGame: WholeCountSchema.positive(),
  }),
  callBudget: z.strictObject({
    callsPerPlayer: WholeCountSchema.positive(),
    callsPerGame: WholeCountSchema.positive(),
  }),
})

export type CurriculumContent = z.infer<typeof CurriculumContentSchema>

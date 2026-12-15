import { z } from 'zod'
import { InstantSchema, WholeCountSchema } from '../platform/Wire'

const NearMissVerdictSchema = z
  .strictObject({
    kind: z.literal('nearMiss'),
  })
  .meta({ id: 'NearMissVerdict' })

const RatedVerdictSchema = z.strictObject({
  word: z.string().min(1),
  gloss: z.string().min(1),
  dueAt: InstantSchema,
  stableWordCount: WholeCountSchema,
  retainedWordCount: WholeCountSchema,
})

const RetainedLessonSchema = z
  .strictObject({
    lessonId: z.string().min(1),
    words: z.array(z.string().min(1)),
  })
  .meta({ id: 'RetainedLesson' })

const CorrectVerdictSchema = RatedVerdictSchema.extend({
  kind: z.literal('correct'),
  retainedLesson: RetainedLessonSchema.nullable(),
}).meta({ id: 'CorrectVerdict' })

const WrongVerdictSchema = RatedVerdictSchema.extend({
  kind: z.literal('wrong'),
}).meta({ id: 'WrongVerdict' })

export const ReviewVerdictSchema = z
  .discriminatedUnion('kind', [NearMissVerdictSchema, CorrectVerdictSchema, WrongVerdictSchema])
  .meta({ id: 'ReviewVerdict' })

export type ReviewVerdict = z.infer<typeof ReviewVerdictSchema>

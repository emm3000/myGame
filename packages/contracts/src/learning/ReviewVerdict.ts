import { z } from 'zod'
import { InstantSchema, WholeCountSchema } from '../platform/Wire'
import { SentenceComparisonSchema } from './SentenceComparison'

const NearMissVerdictSchema = z
  .strictObject({
    kind: z.literal('nearMiss'),
  })
  .meta({ id: 'NearMissVerdict' })

const ComparisonVerdictSchema = SentenceComparisonSchema.extend({
  kind: z.literal('comparison'),
}).meta({ id: 'ComparisonVerdict' })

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
  frame: z.string().min(1).optional(),
}).meta({ id: 'CorrectVerdict' })

const WrongVerdictSchema = RatedVerdictSchema.extend({
  kind: z.literal('wrong'),
  frame: z.string().min(1).optional(),
}).meta({ id: 'WrongVerdict' })

const CloseVerdictSchema = RatedVerdictSchema.extend({
  kind: z.literal('close'),
}).meta({ id: 'CloseVerdict' })

export const ReviewVerdictSchema = z
  .discriminatedUnion('kind', [
    NearMissVerdictSchema,
    ComparisonVerdictSchema,
    CorrectVerdictSchema,
    CloseVerdictSchema,
    WrongVerdictSchema,
  ])
  .meta({ id: 'ReviewVerdict' })

export type ReviewVerdict = z.infer<typeof ReviewVerdictSchema>

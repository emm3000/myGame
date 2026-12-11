import { z } from 'zod'
import { InstantSchema, QuantitySchema, WholeCountSchema } from '../platform/Wire'
import { EarnedSkillSchema } from '../town/EarnedSkill'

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
  openedLevel: WholeCountSchema.positive().nullable(),
})

const RaisedSkillSchema = EarnedSkillSchema.extend({
  level: WholeCountSchema.positive(),
  ratePerHourBefore: QuantitySchema.nullable(),
  ratePerHourAfter: QuantitySchema.nullable(),
  words: z.array(z.string().min(1)),
})

export type RaisedSkill = z.infer<typeof RaisedSkillSchema>

const RetainedLessonSchema = z
  .strictObject({
    lessonId: z.string().min(1),
    words: z.array(z.string().min(1)),
  })
  .meta({ id: 'RetainedLesson' })

const CorrectVerdictSchema = RatedVerdictSchema.extend({
  kind: z.literal('correct'),
  earnedSkill: RaisedSkillSchema.nullable(),
  retainedLesson: RetainedLessonSchema.nullable(),
}).meta({ id: 'CorrectVerdict' })

const WrongVerdictSchema = RatedVerdictSchema.extend({
  kind: z.literal('wrong'),
}).meta({ id: 'WrongVerdict' })

export const ReviewVerdictSchema = z
  .discriminatedUnion('kind', [NearMissVerdictSchema, CorrectVerdictSchema, WrongVerdictSchema])
  .meta({ id: 'ReviewVerdict' })

export type ReviewVerdict = z.infer<typeof ReviewVerdictSchema>

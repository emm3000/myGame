import { z } from 'zod'
import { LessonWordStateSchema } from '../../learning/LessonWordState'
import { BuildingLevelSchema, DurationSecondsSchema, WholeCountSchema } from '../../platform/Wire'
import { ResourceKindSchema } from '../ResourceKind'

export const LessonStateSchema = z.strictObject({
  id: z.string().min(1),
  theme: z.string().min(1),
  durationSeconds: DurationSecondsSchema.positive(),
  requiredSchoolLevel: BuildingLevelSchema,
  skill: z.strictObject({
    resource: ResourceKindSchema,
    ratePercent: WholeCountSchema.positive(),
  }),
  isStudied: z.boolean(),
  words: z.array(LessonWordStateSchema),
  enteringWordCount: WholeCountSchema,
})

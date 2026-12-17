import { z } from 'zod'
import { ChromePhaseSchema } from '../account/ChromePhase'
import { ScaffoldSchema } from '../account/Scaffold'
import { ScaffoldVersionSchema } from '../account/ScaffoldVersion'
import { PlacementBandSchema } from '../placement/PlacementBand'
import { InstantSchema, WholeCountSchema } from '../platform/Wire'
import { LearnerNextStepSchema } from './LearnerNextStep'
import { LessonWordStateSchema } from './LessonWordState'
import { TextTitleSchema } from './TextTitle'

const LessonTopicSchema = z.enum(['work', 'dayToDay'])

const LearnerLessonSchema = z
  .strictObject({
    id: z.string().min(1),
    theme: z.string().min(1),
    topic: LessonTopicSchema,
    isStudied: z.boolean(),
    isRetained: z.boolean(),
    words: z.array(LessonWordStateSchema),
    enteringWordCount: WholeCountSchema,
  })
  .meta({ id: 'LearnerLesson' })

const LearnerBandLineSchema = z
  .strictObject({
    band: PlacementBandSchema,
    count: WholeCountSchema,
    total: WholeCountSchema.positive(),
  })
  .meta({ id: 'LearnerBandLine' })

const LearnerRetainedWordsSchema = z
  .strictObject({
    count: WholeCountSchema,
    total: WholeCountSchema.positive(),
  })
  .meta({ id: 'LearnerRetainedWords' })

export const LearnerOverviewSchema = z
  .strictObject({
    lessons: z.array(LearnerLessonSchema),
    texts: z.array(TextTitleSchema),
    bandLines: z.array(LearnerBandLineSchema),
    learning: z.strictObject({ retainedWords: LearnerRetainedWordsSchema.nullable() }),
    stableWordCount: WholeCountSchema,
    retainedWordCount: WholeCountSchema,
    nextStep: LearnerNextStepSchema,
    chromePhase: ChromePhaseSchema,
    scaffold: ScaffoldSchema,
    scaffoldVersion: ScaffoldVersionSchema,
    nextDueAt: InstantSchema.nullable(),
    readAt: InstantSchema,
  })
  .meta({ id: 'LearnerOverview' })

export type LearnerOverview = z.infer<typeof LearnerOverviewSchema>

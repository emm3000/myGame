import { z } from 'zod'
import { WholeCountSchema } from '../platform/Wire'
import { TextTitleSchema } from './TextTitle'

const ReviewFormatCountsSchema = z
  .strictObject({
    recognition: WholeCountSchema,
    recall: WholeCountSchema,
    sentence: WholeCountSchema,
  })
  .meta({ id: 'ReviewFormatCounts' })

const LearnerReviewsStepSchema = z
  .strictObject({
    kind: z.literal('reviews'),
    count: WholeCountSchema.positive(),
    formats: ReviewFormatCountsSchema,
    readFirst: z.array(z.string().min(1)),
    lessonId: z.string().min(1).nullable(),
  })
  .meta({ id: 'LearnerReviewsStep' })

const LearnerLessonToStudyStepSchema = z
  .strictObject({
    kind: z.literal('lessonToStudy'),
    lessonId: z.string().min(1),
    text: z.lazy(() => TextTitleSchema).nullable(),
  })
  .meta({ id: 'LearnerLessonToStudyStep' })

const LearnerCaughtUpStepSchema = z
  .strictObject({
    kind: z.literal('caughtUp'),
    reason: z.enum(['lessonsDone']),
    text: z.lazy(() => TextTitleSchema).nullable(),
  })
  .meta({ id: 'LearnerCaughtUpStep' })

export const LearnerNextStepSchema = z
  .discriminatedUnion('kind', [
    LearnerReviewsStepSchema,
    LearnerLessonToStudyStepSchema,
    LearnerCaughtUpStepSchema,
  ])
  .meta({ id: 'LearnerNextStep' })

export type LearnerNextStep = z.infer<typeof LearnerNextStepSchema>

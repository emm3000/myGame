import { z } from 'zod'
import { InstantSchema } from '../platform/Wire'
import { FrameSpanSchema } from './FrameSpan'
import { SentenceComparisonSchema } from './SentenceComparison'

const ReviewedWordSchema = z.strictObject({
  wordId: z.string().min(1),
  lessonId: z.string().min(1),
  dueAt: InstantSchema,
})

const RecognitionReviewSchema = ReviewedWordSchema.extend({
  mode: z.literal('recognition'),
  word: z.string().min(1),
  frame: z.array(FrameSpanSchema).min(1),
  choices: z.array(
    z.strictObject({
      choiceId: z.string().min(1),
      gloss: z.string().min(1),
    }),
  ),
}).meta({ id: 'RecognitionReview' })

const RecallReviewSchema = ReviewedWordSchema.extend({
  mode: z.literal('recall'),
  gloss: z.string().min(1),
  gappedFrame: z.array(FrameSpanSchema).min(1),
}).meta({ id: 'RecallReview' })

const SentenceReviewSchema = ReviewedWordSchema.extend({
  mode: z.literal('sentence'),
  gloss: z.string().min(1),
  gappedFrame: z.array(FrameSpanSchema).min(1),
  comparison: SentenceComparisonSchema.nullable(),
}).meta({ id: 'SentenceReview' })

export const DueReviewSchema = z
  .discriminatedUnion('mode', [RecognitionReviewSchema, RecallReviewSchema, SentenceReviewSchema])
  .meta({ id: 'DueReview' })

export type DueReview = z.infer<typeof DueReviewSchema>

import { z } from 'zod'

const NaturalFeedbackSchema = z
  .strictObject({ kind: z.literal('natural') })
  .meta({ id: 'NaturalFeedback' })

const CorrectedFeedbackSchema = z
  .strictObject({ kind: z.literal('corrected'), correction: z.string().min(1).optional() })
  .meta({ id: 'CorrectedFeedback' })

const UnclearFeedbackSchema = z
  .strictObject({ kind: z.literal('unclear') })
  .meta({ id: 'UnclearFeedback' })

export const SentenceFeedbackSchema = z
  .discriminatedUnion('kind', [
    NaturalFeedbackSchema,
    CorrectedFeedbackSchema,
    UnclearFeedbackSchema,
  ])
  .meta({ id: 'SentenceFeedback' })

export type SentenceFeedback = z.infer<typeof SentenceFeedbackSchema>

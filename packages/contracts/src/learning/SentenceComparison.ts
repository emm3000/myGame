import { z } from 'zod'

const ComparedFrameSpanSchema = z
  .strictObject({
    text: z.string().min(1),
    isMissed: z.boolean(),
  })
  .meta({ id: 'ComparedFrameSpan' })

const ComparedTypedSpanSchema = z
  .strictObject({
    text: z.string().min(1),
    isExtra: z.boolean(),
  })
  .meta({ id: 'ComparedTypedSpan' })

export const SentenceComparisonSchema = z
  .strictObject({
    word: z.string().min(1),
    frame: z.array(ComparedFrameSpanSchema).min(1),
    typed: z.array(ComparedTypedSpanSchema),
  })
  .meta({ id: 'SentenceComparison' })

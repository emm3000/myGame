import { z } from 'zod'
import { FrameSpanSchema } from './FrameSpan'
import { WordSupportSchema } from './WordSupport'

const WordStandingSchema = z.enum(['notStarted', 'recognize', 'recall', 'hold', 'retained'])

const WordReadingSchema = z.strictObject({
  word: z.string().min(1),
  frame: z.array(FrameSpanSchema).min(1),
})

export const LessonWordStateSchema = z.strictObject({
  wordId: z.string().min(1),
  standing: WordStandingSchema,
  reading: WordReadingSchema.nullable(),
  support: z.lazy(() => WordSupportSchema).nullable(),
})

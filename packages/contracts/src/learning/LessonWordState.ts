import { z } from 'zod'
import { KeepGoingSpanSchema } from './KeepGoingSpan'
import { WordSupportSchema } from './WordSupport'

const WordStandingSchema = z.enum(['notStarted', 'recognize', 'recall', 'hold', 'retained'])

const LessonWordReadingSchema = z
  .strictObject({
    word: z.string().min(1),
    frame: z.array(KeepGoingSpanSchema).min(1),
  })
  .meta({ id: 'LessonWordReading' })

export const LessonWordStateSchema = z
  .strictObject({
    wordId: z.string().min(1),
    word: z.string().min(1).nullable(),
    standing: WordStandingSchema,
    reading: z.lazy(() => LessonWordReadingSchema).nullable(),
    support: z.lazy(() => WordSupportSchema).nullable(),
  })
  .meta({ id: 'LessonWord' })

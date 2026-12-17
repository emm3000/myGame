import { z } from 'zod'
import { WholeCountSchema } from '../platform/Wire'
import { KeepGoingSpanSchema } from './KeepGoingSpan'
import { WordSupportSchema } from './WordSupport'

const ReadableWordSchema = z
  .strictObject({
    wordId: z.string().min(1),
    word: z.string().min(1),
    support: WordSupportSchema,
    frame: z.array(KeepGoingSpanSchema).min(1),
  })
  .meta({ id: 'ReadableWord' })

export const LessonReadingSchema = z
  .strictObject({
    lessonId: z.string().min(1),
    words: z.array(ReadableWordSchema),
    keptCount: WholeCountSchema,
  })
  .meta({ id: 'LessonReading' })

export type LessonReading = z.infer<typeof LessonReadingSchema>

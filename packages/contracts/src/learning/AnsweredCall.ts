import { z } from 'zod'
import { CallPhrasesSchema } from './CallPhrases'

export const AnsweredCallSchema = z
  .strictObject({
    callId: z.uuid(),
    phrases: CallPhrasesSchema,
    firstLine: z.string().min(1),
  })
  .meta({ id: 'AnsweredCall' })

export type AnsweredCall = z.infer<typeof AnsweredCallSchema>

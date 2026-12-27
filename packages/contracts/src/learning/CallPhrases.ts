import { z } from 'zod'

const CallPhraseSchema = z
  .strictObject({
    wordId: z.string().min(1),
    phrase: z.string().min(1),
    meaning: z.string().min(1),
  })
  .meta({ id: 'CallPhrase' })

export const CallPhrasesSchema = z.array(CallPhraseSchema).length(3)

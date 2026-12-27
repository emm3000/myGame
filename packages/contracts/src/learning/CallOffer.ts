import { z } from 'zod'
import { CallPhrasesSchema } from './CallPhrases'

export const CallOfferSchema = z
  .strictObject({ phrases: CallPhrasesSchema })
  .meta({ id: 'CallOffer' })

export type CallOffer = z.infer<typeof CallOfferSchema>

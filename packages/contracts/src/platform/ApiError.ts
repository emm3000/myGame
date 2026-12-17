import { z } from 'zod'
import { ApiErrorKindSchema } from './ApiErrorKind'
import { InstantSchema } from './Wire'

const BareApiErrorSchema = z
  .strictObject({
    kind: ApiErrorKindSchema.exclude(['FeedbackBudgetSpent', 'OwnSentenceRefused']),
  })
  .meta({ id: 'BareApiError' })

const FeedbackBudgetSpentErrorSchema = z
  .strictObject({
    kind: z.literal('FeedbackBudgetSpent'),
    params: z.strictObject({ nextAt: InstantSchema }),
  })
  .meta({ id: 'FeedbackBudgetSpentError' })

const OwnSentenceRefusedErrorSchema = z
  .strictObject({
    kind: z.literal('OwnSentenceRefused'),
    params: z.strictObject({ fault: z.enum(['blank', 'tooLong', 'noLetter', 'notLatin']) }),
  })
  .meta({ id: 'OwnSentenceRefusedError' })

export const ApiErrorSchema = z
  .discriminatedUnion('kind', [
    BareApiErrorSchema,
    FeedbackBudgetSpentErrorSchema,
    OwnSentenceRefusedErrorSchema,
  ])
  .meta({ id: 'ApiError' })

export type ApiError = z.infer<typeof ApiErrorSchema>

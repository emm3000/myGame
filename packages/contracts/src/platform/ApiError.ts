import { z } from 'zod'
import { SaidWordIdsSchema } from '../learning/calls/CallProgress'
import { ApiErrorKindSchema } from './ApiErrorKind'
import { InstantSchema, WholeCountSchema } from './Wire'

const BareApiErrorSchema = z
  .strictObject({
    kind: ApiErrorKindSchema.exclude([
      'FeedbackBudgetSpent',
      'OwnSentenceRefused',
      'CallBudgetSpent',
      'ReplyRefused',
      'CallUnavailable',
    ]),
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

const CallBudgetSpentErrorSchema = z
  .strictObject({
    kind: z.literal('CallBudgetSpent'),
    params: z.strictObject({ nextAt: InstantSchema }),
  })
  .meta({ id: 'CallBudgetSpentError' })

const ReplyRefusedErrorSchema = z
  .strictObject({
    kind: z.literal('ReplyRefused'),
    params: z.strictObject({
      fault: z.enum(['blank', 'tooLong', 'noLetter', 'notLatin', 'outOfTurn']),
    }),
  })
  .meta({ id: 'ReplyRefusedError' })

const CallUnavailableErrorSchema = z
  .strictObject({
    kind: z.literal('CallUnavailable'),
    params: z.strictObject({
      resendsLeft: WholeCountSchema.max(2),
      saidWordIds: SaidWordIdsSchema,
    }),
  })
  .meta({ id: 'CallUnavailableError' })

export const ApiErrorSchema = z
  .discriminatedUnion('kind', [
    BareApiErrorSchema,
    FeedbackBudgetSpentErrorSchema,
    OwnSentenceRefusedErrorSchema,
    CallBudgetSpentErrorSchema,
    ReplyRefusedErrorSchema,
    CallUnavailableErrorSchema,
  ])
  .meta({ id: 'ApiError' })

export type ApiError = z.infer<typeof ApiErrorSchema>

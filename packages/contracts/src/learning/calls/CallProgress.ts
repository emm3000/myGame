import { z } from 'zod'

export const SaidWordIdsSchema = z.array(z.string().min(1)).max(3)

export const CallProgressSchema = z
  .strictObject({
    line: z.string().min(1),
    saidWordIds: SaidWordIdsSchema,
    isLast: z.boolean(),
  })
  .meta({ id: 'CallProgress' })

export type CallProgress = z.infer<typeof CallProgressSchema>

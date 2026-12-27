import { z } from 'zod'

export const CallProgressSchema = z
  .strictObject({
    line: z.string().min(1),
    saidWordIds: z.array(z.string().min(1)).max(3),
    isLast: z.boolean(),
  })
  .meta({ id: 'CallProgress' })

export type CallProgress = z.infer<typeof CallProgressSchema>

import { z } from 'zod'

const CallExchangeSchema = z
  .strictObject({
    reply: z.string().min(1),
    line: z.string().min(1),
  })
  .meta({ id: 'CallExchange' })

export const CallReplyRequestSchema = z.strictObject({
  turn: z.number().int().min(1),
  reply: z.string(),
  exchanges: z.array(CallExchangeSchema),
})

export type CallReplyRequest = z.infer<typeof CallReplyRequestSchema>

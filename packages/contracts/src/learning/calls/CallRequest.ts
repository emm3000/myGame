import { z } from 'zod'

export const CallRequestSchema = z.object({
  callId: z.uuid(),
})

export type CallRequest = z.infer<typeof CallRequestSchema>

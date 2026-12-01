import { z } from 'zod'
import { FrameSpanSchema } from './FrameSpan'

export const KeepGoingSpanSchema = FrameSpanSchema.extend({
  isReadWord: z.boolean(),
}).meta({ id: 'KeepGoingSpan' })

export type KeepGoingSpan = z.infer<typeof KeepGoingSpanSchema>

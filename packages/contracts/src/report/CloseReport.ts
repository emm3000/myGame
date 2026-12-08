import { z } from 'zod'
import { InstantSchema } from '../platform/Wire'

export const CloseReportSchema = z.object({
  readAt: InstantSchema.optional(),
})

export type CloseReport = z.infer<typeof CloseReportSchema>

import { z } from 'zod'
import { DraftSchema } from './Draft'
import { FrameWorksheetRowSchema } from './FrameWorksheetRow'

export const DraftVerdictSchema = z.union([
  z.strictObject({ draft: DraftSchema, failures: z.array(z.string()).min(1) }),
  z.strictObject({ draft: DraftSchema, row: FrameWorksheetRowSchema }),
])

export type DraftVerdict = z.infer<typeof DraftVerdictSchema>

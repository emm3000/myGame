import { z } from 'zod'

export const FrameWorksheetRowSchema = z.strictObject({
  wordId: z.string(),
  word: z.string(),
  frame: z.string(),
  glossEs: z.string().nullable(),
  definition: z.string().nullable(),
  anchorFrame: z.string(),
  filledGaps: z.array(z.string()),
})

export type FrameWorksheetRow = z.infer<typeof FrameWorksheetRowSchema>

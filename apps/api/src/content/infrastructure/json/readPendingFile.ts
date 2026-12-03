import { readFileSync } from 'node:fs'
import { LexiconContentSchema } from '@mygame/contracts'
import { z } from 'zod'
import { DraftSchema } from './Draft'

const PendingFileSchema = z.union([z.array(DraftSchema), z.array(LexiconContentSchema.element)])

export type PendingFile = z.infer<typeof PendingFileSchema>

export const readPendingFile = (path: string): PendingFile => {
  try {
    return PendingFileSchema.parse(JSON.parse(readFileSync(path, 'utf8')))
  } catch (cause) {
    throw new Error(`Pending file ${path} is malformed`, { cause })
  }
}

import { readFileSync } from 'node:fs'
import { z } from 'zod'
import { type Draft, DraftSchema } from './Draft'

export const readDraftsFile = (path: string): ReadonlyArray<Draft> => {
  try {
    return z.array(DraftSchema).parse(JSON.parse(readFileSync(path, 'utf8')))
  } catch (cause) {
    throw new Error(`Drafts file ${path} is malformed`, { cause })
  }
}

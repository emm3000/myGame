import { readFileSync } from 'node:fs'
import { join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { headwordOf } from '@mygame/domain'
import { z } from 'zod'
import { readLessonContentFiles } from '../infrastructure/json/readLessonContentFiles'
import { readStoryFile } from '../infrastructure/json/readStoryFile'
import type { GateContent } from './GateContent'

const englishCatalog = fileURLToPath(
  new URL('../../../../../packages/catalog/en.json', import.meta.url),
)

const spokenHeader = 'Lemma,Rank,SFI,U'

const unrankedField = '#N/A'

const transcriptionTags: ReadonlySet<string> = new Set(['pause', 'unclear', 'laugh'])

const decimal = z.string().regex(/^\d+(\.\d+)?$/)

const SpokenRowSchema = z.tuple([
  z.string().regex(/^[A-Za-z]+$/),
  z
    .string()
    .regex(/^[1-9]\d*$/)
    .transform(Number),
  decimal,
  decimal,
])

const spokenRowsOf = (path: string): ReadonlyArray<ReadonlyArray<string>> => {
  const [header, ...rows] = readFileSync(path, 'utf8').split(/\r?\n/)
  if (header !== spokenHeader) {
    throw new Error(`unexpected header ${header}`)
  }
  return rows
    .filter((row) => row !== '')
    .map((row) => row.split(','))
    .filter(([, rank]) => rank !== unrankedField)
}

const spokenRanksOfFile = (directory: string): ReadonlyMap<string, number> => {
  const path = join(directory, 'lessons', 'ngsl-spoken-1.2.csv')
  try {
    return new Map(
      spokenRowsOf(path)
        .map((row) => SpokenRowSchema.parse(row))
        .map(([lemma, rank]) => [headwordOf(lemma), rank] as const)
        .filter(([lemma]) => !transcriptionTags.has(lemma)),
    )
  } catch (cause) {
    throw new Error(`Content file ${path} is malformed`, { cause })
  }
}

export const readGateContent = (directory: string): GateContent => ({
  ...readLessonContentFiles(directory),
  story: readStoryFile(directory),
  spokenRanks: spokenRanksOfFile(directory),
  englishMessages: z
    .record(z.string(), z.string())
    .parse(JSON.parse(readFileSync(englishCatalog, 'utf8'))),
})

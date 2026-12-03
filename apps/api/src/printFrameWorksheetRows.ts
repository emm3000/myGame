import { resolve } from 'node:path'
import { frameWorksheetRowsOf } from '#content/infrastructure/json/frameWorksheetRowsOf'
import {
  readBaseLexiconFile,
  readLessonContentFiles,
} from '#content/infrastructure/json/readLessonContentFiles'

const [contentDirectory, basePath] = process.argv.slice(2)
if (contentDirectory === undefined || basePath === undefined) {
  throw new Error(
    'usage: pnpm --filter @mygame/api content:worksheet-rows <content directory> <base words.json>',
  )
}
const callerDirectory = process.env.INIT_CWD ?? process.cwd()
const content = readLessonContentFiles(resolve(callerDirectory, contentDirectory))
const base = readBaseLexiconFile(resolve(callerDirectory, basePath))
process.stdout.write(`${JSON.stringify(frameWorksheetRowsOf(content, base), null, 2)}\n`)

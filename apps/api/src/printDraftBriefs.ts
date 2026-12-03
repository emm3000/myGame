import { resolve } from 'node:path'
import { parseArgs } from 'node:util'
import { draftBriefsOf } from '#content/gate/draftBriefsOf'
import { readLessonContentFiles } from '#content/infrastructure/json/readLessonContentFiles'
import { readPendingFile } from '#content/infrastructure/json/readPendingFile'

const usage =
  'usage: pnpm --filter @mygame/api content:briefs <content directory> --count <n> [--pending <path>]...'

const { values, positionals } = parseArgs({
  allowPositionals: true,
  options: {
    count: { type: 'string' },
    pending: { type: 'string', multiple: true, default: [] },
  },
})
const [contentDirectory, ...extraPositionals] = positionals
const count = Number(values.count)
if (
  contentDirectory === undefined ||
  extraPositionals.length > 0 ||
  !Number.isInteger(count) ||
  count < 1
) {
  throw new Error(usage)
}
const callerDirectory = process.env.INIT_CWD ?? process.cwd()
const content = readLessonContentFiles(resolve(callerDirectory, contentDirectory))
const pending = values.pending.map((path) => readPendingFile(resolve(callerDirectory, path)))
process.stdout.write(`${JSON.stringify(draftBriefsOf(content, { count, pending }), null, 2)}\n`)

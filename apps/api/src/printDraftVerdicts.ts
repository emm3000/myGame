import { resolve } from 'node:path'
import { contentGateFailuresOf } from '#content/gate/checks/contentGateFailuresOf'
import { draftVerdictsOf } from '#content/gate/draftVerdictsOf'
import { readGateContent } from '#content/gate/readGateContent'
import { readDraftsFile } from '#content/infrastructure/json/readDraftsFile'

const [contentDirectory, draftsPath] = process.argv.slice(2)
if (contentDirectory === undefined || draftsPath === undefined) {
  throw new Error(
    'usage: pnpm --filter @mygame/api content:drafts <content directory> <drafts file>',
  )
}
const callerDirectory = process.env.INIT_CWD ?? process.cwd()
const content = readGateContent(resolve(callerDirectory, contentDirectory))
const contentFailures = contentGateFailuresOf(content)
if (contentFailures.length > 0) {
  throw new Error(
    `The content directory fails its own gate, so no draft is checked:\n${contentFailures.join('\n')}`,
  )
}
const drafts = readDraftsFile(resolve(callerDirectory, draftsPath))
process.stdout.write(`${JSON.stringify(draftVerdictsOf(content, drafts), null, 2)}\n`)

import { execFileSync } from 'node:child_process'
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, relative } from 'node:path'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { z } from 'zod'
import { type DraftBrief, DraftBriefSchema } from '#content/infrastructure/json/DraftBrief'
import { apiPackagePath } from './apiPackagePath.testSupport'

const shippedContent = apiPackagePath('content')

const printedBy = (callerDirectory: string, ...commandArguments: ReadonlyArray<string>): string =>
  execFileSync(
    process.execPath,
    ['--import', 'tsx', apiPackagePath('src/printDraftBriefs.ts'), ...commandArguments],
    {
      cwd: apiPackagePath('.'),
      env: { ...process.env, INIT_CWD: callerDirectory },
      encoding: 'utf8',
      maxBuffer: 64 * 1024 * 1024,
      timeout: 60_000,
    },
  )

const briefsOf = (printed: string): ReadonlyArray<DraftBrief> =>
  z.array(DraftBriefSchema).parse(JSON.parse(printed))

describe('printDraftBriefs', () => {
  let callerDirectory = ''

  beforeAll(() => {
    callerDirectory = mkdtempSync(join(tmpdir(), 'mygame-draft-briefs-'))
  })

  afterAll(() => {
    rmSync(callerDirectory, { recursive: true, force: true })
  })

  it('prints nothing but a JSON array of as many briefs as the count asks', () => {
    const printed = printedBy(callerDirectory, shippedContent, '--count', '10')

    expect(briefsOf(printed)).toHaveLength(10)
  }, 30_000)

  it('prints each brief of the shipped content in at most 20 000 bytes', () => {
    const printed = printedBy(callerDirectory, shippedContent, '--count', '10')

    const longestBriefBytes = Math.max(
      ...briefsOf(printed).map((brief) => Buffer.byteLength(JSON.stringify(brief))),
    )

    expect(longestBriefBytes).toBeLessThanOrEqual(20_000)
  }, 30_000)

  it("reads the content directory and every pending file from the caller's directory", () => {
    const [first, second] = briefsOf(printedBy(callerDirectory, shippedContent, '--count', '2'))
    const draftOf = (brief: DraftBrief | undefined) => ({
      wordId: brief?.wordId,
      fromLessonId: brief?.fromLessonId,
      frame: 'A frame no words.json holds.',
    })
    writeFileSync(join(callerDirectory, 'first-drafts.json'), JSON.stringify([draftOf(first)]))
    writeFileSync(join(callerDirectory, 'second-drafts.json'), JSON.stringify([draftOf(second)]))

    const printed = printedBy(
      callerDirectory,
      relative(callerDirectory, shippedContent),
      '--count',
      '2',
      '--pending',
      'first-drafts.json',
      '--pending',
      'second-drafts.json',
    )

    const wordIds = briefsOf(printed).map(({ wordId }) => wordId)
    expect(wordIds).not.toContain(first?.wordId)
    expect(wordIds).not.toContain(second?.wordId)
  }, 30_000)
})

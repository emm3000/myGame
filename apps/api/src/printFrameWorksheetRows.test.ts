import { execFileSync } from 'node:child_process'
import { cpSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, relative } from 'node:path'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { z } from 'zod'
import {
  type FrameWorksheetRow,
  FrameWorksheetRowSchema,
} from '#content/infrastructure/json/FrameWorksheetRow'
import { apiPackagePath } from './apiPackagePath.testSupport'

const shippedContent = apiPackagePath('content')

const shippedWords = apiPackagePath('content/lessons/words.json')

const contentWithHomesLastFrameRewritten = (directory: string): string => {
  const content = join(directory, 'content')
  cpSync(shippedContent, content, { recursive: true })
  const words = join(content, 'lessons', 'words.json')
  const [home, ...rest] = JSON.parse(readFileSync(words, 'utf8'))
  const rewrittenFrame = {
    frame: 'Is this your home?',
    gappedFrame: 'Is this your ____?',
    fromLessonId: 'lesson-26',
  }
  const frames = [...home.frames.slice(0, -1), rewrittenFrame]
  writeFileSync(words, JSON.stringify([{ ...home, frames }, ...rest]))
  return content
}

const printedBy = (
  entry: string,
  callerDirectory: string,
  ...commandArguments: ReadonlyArray<string>
): string =>
  execFileSync(
    process.execPath,
    ['--import', 'tsx', apiPackagePath(`src/${entry}`), ...commandArguments],
    {
      cwd: apiPackagePath('.'),
      env: { ...process.env, INIT_CWD: callerDirectory },
      encoding: 'utf8',
      maxBuffer: 64 * 1024 * 1024,
      timeout: 60_000,
    },
  )

const rowsOf = (printed: string): ReadonlyArray<FrameWorksheetRow> =>
  z.array(FrameWorksheetRowSchema).parse(JSON.parse(printed))

describe('printFrameWorksheetRows', () => {
  let callerDirectory = ''
  let emptyBase = ''

  beforeAll(() => {
    callerDirectory = mkdtempSync(join(tmpdir(), 'mygame-worksheet-rows-'))
    emptyBase = join(callerDirectory, 'base-words.json')
    writeFileSync(emptyBase, '[]')
  })

  afterAll(() => {
    rmSync(callerDirectory, { recursive: true, force: true })
  })

  it('prints nothing but a JSON array of rows the row schema parses', () => {
    const printed = printedBy(
      'printFrameWorksheetRows.ts',
      callerDirectory,
      shippedContent,
      emptyBase,
    )

    expect(rowsOf(printed).length).toBeGreaterThan(0)
  }, 30_000)

  it('prints as many rows as the Markdown worksheet prints on the same base', () => {
    const markdownLines = printedBy('printFrameWorksheet.ts', callerDirectory, emptyBase)
      .trimEnd()
      .split('\n')

    const printed = printedBy(
      'printFrameWorksheetRows.ts',
      callerDirectory,
      shippedContent,
      emptyBase,
    )

    expect(rowsOf(printed)).toHaveLength(markdownLines.length - 2)
  }, 30_000)

  it('prints the rows of the content directory it is given', () => {
    const content = contentWithHomesLastFrameRewritten(callerDirectory)

    const printed = printedBy('printFrameWorksheetRows.ts', callerDirectory, content, shippedWords)

    expect(rowsOf(printed).map(({ wordId, frame }) => [wordId, frame])).toEqual([
      ['lesson-1-1', 'Is this your home?'],
    ])
  }, 30_000)

  it("reads the content directory and the base from the caller's directory", () => {
    const printed = printedBy(
      'printFrameWorksheetRows.ts',
      callerDirectory,
      relative(callerDirectory, shippedContent),
      'base-words.json',
    )

    expect(rowsOf(printed).length).toBeGreaterThan(0)
  }, 30_000)
})

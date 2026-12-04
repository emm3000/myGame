import { execFileSync } from 'node:child_process'
import { cpSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, relative } from 'node:path'
import { LexiconContentSchema } from '@mygame/contracts'
import { afterAll, beforeAll, describe, expect, it } from 'vitest'
import { z } from 'zod'
import type { Draft } from '#content/infrastructure/json/Draft'
import { type DraftVerdict, DraftVerdictSchema } from '#content/infrastructure/json/DraftVerdict'
import { FrameWorksheetRowSchema } from '#content/infrastructure/json/FrameWorksheetRow'
import { apiPackagePath } from './apiPackagePath.testSupport'

const shippedContent = apiPackagePath('content')

type CommandRun = { readonly status: number; readonly stdout: string; readonly stderr: string }

const runOf = (callerDirectory: string, ...commandArguments: ReadonlyArray<string>): CommandRun => {
  try {
    const stdout = execFileSync(
      process.execPath,
      ['--import', 'tsx', apiPackagePath('src/printDraftVerdicts.ts'), ...commandArguments],
      {
        cwd: apiPackagePath('.'),
        env: { ...process.env, INIT_CWD: callerDirectory },
        encoding: 'utf8',
        maxBuffer: 64 * 1024 * 1024,
        timeout: 60_000,
        stdio: ['ignore', 'pipe', 'pipe'],
      },
    )
    return { status: 0, stdout, stderr: '' }
  } catch (thrown) {
    return z.object({ status: z.number(), stdout: z.string(), stderr: z.string() }).parse(thrown)
  }
}

const verdictsOf = (printed: string): ReadonlyArray<DraftVerdict> =>
  z.array(DraftVerdictSchema).parse(JSON.parse(printed))

const copiedContent = (directory: string, name: string): string => {
  const content = join(directory, name)
  cpSync(shippedContent, content, { recursive: true })
  return content
}

const wordsPath = (content: string): string => join(content, 'lessons', 'words.json')

const lexiconOf = (content: string) =>
  LexiconContentSchema.parse(JSON.parse(readFileSync(wordsPath(content), 'utf8')))

const contentWithOneLaterFrameTakenOut = (directory: string): { content: string; taken: Draft } => {
  const content = copiedContent(directory, 'content-with-room')
  const lexicon = lexiconOf(content)
  const entry = lexicon.find(({ frames }) => frames.length === 2)
  const [anchor, later] = entry?.frames ?? []
  if (
    entry === undefined ||
    anchor === undefined ||
    later === undefined ||
    !('fromLessonId' in later)
  ) {
    throw new Error('the shipped lexicon holds no word with two frames')
  }
  const rewritten = lexicon.map((word) =>
    word.id === entry.id ? { ...word, frames: [anchor] } : word,
  )
  writeFileSync(wordsPath(content), JSON.stringify(rewritten))
  return {
    content,
    taken: { wordId: entry.id, fromLessonId: later.fromLessonId, frame: later.frame },
  }
}

const contentWithABrokenAnchor = (directory: string): string => {
  const content = copiedContent(directory, 'content-broken')
  const [first, ...rest] = lexiconOf(content)
  if (first === undefined) {
    throw new Error('the shipped lexicon is empty')
  }
  const [anchor, ...laterFrames] = first.frames
  const broken = { ...first, frames: [{ ...anchor, gappedFrame: anchor.frame }, ...laterFrames] }
  writeFileSync(wordsPath(content), JSON.stringify([broken, ...rest]))
  return content
}

describe('printDraftVerdicts', () => {
  let callerDirectory = ''

  beforeAll(() => {
    callerDirectory = mkdtempSync(join(tmpdir(), 'mygame-draft-verdicts-'))
  })

  afterAll(() => {
    rmSync(callerDirectory, { recursive: true, force: true })
  })

  it("prints one JSON array of each draft's failures or worksheet row, in the drafts' order", () => {
    const { content, taken } = contentWithOneLaterFrameTakenOut(callerDirectory)
    const unplaceable = { ...taken, fromLessonId: 'lesson-0' }
    writeFileSync(join(callerDirectory, 'drafts.json'), JSON.stringify([taken, unplaceable]))

    const run = runOf(callerDirectory, relative(callerDirectory, content), 'drafts.json')

    const [placed, dropped] = verdictsOf(run.stdout)
    expect(
      placed !== undefined && 'row' in placed && FrameWorksheetRowSchema.parse(placed.row).frame,
    ).toBe(taken.frame)
    expect(dropped !== undefined && 'failures' in dropped && dropped.draft).toEqual(unplaceable)
  }, 30_000)

  it('refuses a content directory whose own gate fails before it checks any draft', () => {
    const content = contentWithABrokenAnchor(callerDirectory)
    writeFileSync(join(callerDirectory, 'no-drafts.json'), '[]')

    const run = runOf(callerDirectory, content, 'no-drafts.json')

    expect({ status: run.status, stdout: run.stdout }).toEqual({ status: 1, stdout: '' })
  }, 30_000)
})

import { mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import { replaceFolder } from './replaceFolder'

describe('replaceFolder', () => {
  let folder: string
  let source: string
  let copy: string

  beforeEach(() => {
    folder = mkdtempSync(join(tmpdir(), 'mygame-replaced-folder-'))
    source = join(folder, 'source')
    copy = join(folder, 'resources', 'copy')
    mkdirSync(source)
  })

  afterEach(() => {
    rmSync(folder, { recursive: true })
  })

  it('copies every file byte for byte, a hidden one included', () => {
    const windowsLines = Buffer.from([0xef, 0xbb, 0xbf, 0x61, 0x0d, 0x0a, 0xff])
    writeFileSync(join(source, 'words.csv'), windowsLines)
    writeFileSync(join(source, '.gitattributes'), 'words.csv -text\n')

    replaceFolder(source, copy)

    expect(readdirSync(copy)).toEqual(['.gitattributes', 'words.csv'])
    expect(readFileSync(join(copy, 'words.csv'))).toEqual(windowsLines)
  })

  it('deletes the copy of a file that left the source', () => {
    writeFileSync(join(source, 'lesson-1.json'), '{}')
    mkdirSync(copy, { recursive: true })
    writeFileSync(join(copy, 'lesson-2.json'), '{}')

    replaceFolder(source, copy)

    expect(readdirSync(copy)).toEqual(['lesson-1.json'])
  })

  it('keeps the copy when the source does not exist', () => {
    const missing = join(folder, 'missing')
    mkdirSync(copy, { recursive: true })
    writeFileSync(join(copy, 'lesson-1.json'), '{}')

    expect(() => replaceFolder(missing, copy)).toThrow()

    expect(readdirSync(copy)).toEqual(['lesson-1.json'])
  })
})

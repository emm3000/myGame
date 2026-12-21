import { mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { afterEach, beforeEach, describe, expect, it } from 'vitest'
import type { RecordedSitting } from './recordSittings'
import { writeRecordFiles } from './writeRecordFiles'

const emptySitting: RecordedSitting = { instant: '2026-12-20T08:00:00Z', seeds: [], exchanges: [] }

const document = {
  paths: {
    '/health': { get: { responses: {} } },
    '/auth/sign-out': { post: { responses: {} } },
    '/auth/session': { get: { responses: { 200: {} } } },
  },
}

describe('writeRecordFiles', () => {
  let resources: string
  let folder: string

  beforeEach(() => {
    resources = mkdtempSync(join(tmpdir(), 'mygame-record-files-'))
    folder = join(resources, 'hono')
  })

  afterEach(() => {
    rmSync(resources, { recursive: true })
  })

  it('writes one file per route, named after it', () => {
    writeRecordFiles(folder, { getHealth: [emptySitting], postAuthSignOut: [] }, document)

    expect(readdirSync(folder)).toEqual(['getHealth.json', 'postAuthSignOut.json'])
    expect(JSON.parse(readFileSync(join(folder, 'getHealth.json'), 'utf8'))).toEqual([emptySitting])
  })

  it('deletes the file of a route whose sittings are gone', () => {
    writeRecordFiles(folder, { getHealth: [], postAuthSignOut: [] }, document)

    writeRecordFiles(folder, { getHealth: [] }, document)

    expect(readdirSync(folder)).toEqual(['getHealth.json'])
  })

  it('deletes nothing but the .json files directly in its folder', () => {
    mkdirSync(join(folder, 'nested.json'), { recursive: true })
    writeFileSync(join(folder, 'nested.json', 'kept.json'), '')
    writeFileSync(join(folder, 'notes.txt'), '')
    writeFileSync(join(resources, 'beside.json'), '')

    writeRecordFiles(folder, {}, document)

    expect(readdirSync(resources, { recursive: true }).toSorted()).toEqual([
      'beside.json',
      'hono',
      'hono/nested.json',
      'hono/nested.json/kept.json',
      'hono/notes.txt',
    ])
  })

  it('refuses a record that lacks a declared status', () => {
    expect(() => writeRecordFiles(folder, { getAuthSession: [emptySitting] }, document)).toThrow(
      'the record lacks GET /auth/session 200',
    )
  })

  it('leaves the printed files as they were when it refuses a record', () => {
    writeRecordFiles(folder, { getHealth: [emptySitting] }, document)

    expect(() => writeRecordFiles(folder, { getAuthSession: [emptySitting] }, document)).toThrow()

    expect(readdirSync(folder)).toEqual(['getHealth.json'])
  })
})

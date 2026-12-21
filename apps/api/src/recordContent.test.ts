import type { Band, PlacementWord } from '@mygame/domain'
import { Client } from 'pg'
import { beforeAll, describe, expect, it } from 'vitest'
import { readJsonLessonLibrary } from '#content/infrastructure/json/readJsonLessonLibrary'
import { recordContent } from './recordContent'
import { recordSittings, type ScriptedSitting } from './recordSittings'

function databaseUrl(): string {
  const url = process.env.DATABASE_URL
  if (!url) {
    throw new Error('DATABASE_URL is not set')
  }
  return url
}

const anaBeginsAPlacement: ScriptedSitting = {
  instant: '2026-12-21T08:00:00Z',
  seeds: [],
  exchanges: [
    {
      method: 'POST',
      path: '/auth/sign-up',
      headers: { 'content-type': 'application/json' },
      body: '{"email":"ana@example.com","password":"hierro-y-lana","scaffold":"es"}',
    },
    { method: 'POST', path: '/placement', headers: { cookie: 'session=record-token-1' } },
  ],
}

type DrawnWord = { readonly band: Band; readonly wordId: string }

const storedDraw = async (): Promise<ReadonlyArray<DrawnWord>> => {
  const client = new Client({ connectionString: databaseUrl() })
  await client.connect()
  try {
    const { rows } = await client.query<DrawnWord>(
      'SELECT band, word_id AS "wordId" FROM placement_words ORDER BY band, position',
    )
    return rows
  } finally {
    await client.end()
  }
}

describe('the record content', () => {
  const bandOneWords = readJsonLessonLibrary(recordContent).placementWordsOf(1)
  let beginStatus: number | undefined
  let drawnWords: ReadonlyArray<DrawnWord>

  beforeAll(async () => {
    const [sitting] = await recordSittings(databaseUrl(), [anaBeginsAPlacement])
    beginStatus = sitting?.exchanges[1]?.answer.status
    drawnWords = await storedDraw()
  })

  const isDrawn = ({ id }: PlacementWord): boolean => drawnWords.some(({ wordId }) => wordId === id)

  it('offers a placement', () => {
    expect(beginStatus).toBe(200)
  })

  it('gives a placement 30 words of band 1 and 30 of band 2', () => {
    const drawnOf = (band: Band): number => drawnWords.filter((word) => word.band === band).length

    expect([drawnOf(1), drawnOf(2), drawnWords.length]).toEqual([30, 30, 60])
  })

  it('leaves a word of band 1 that is not chrome out of the draw', () => {
    const leftOut = bandOneWords.filter((word) => !word.isChrome && !isDrawn(word))

    expect(leftOut.map(({ word }) => word)).toEqual(['phone'])
  })

  it('draws no chrome word', () => {
    const chromeWords = bandOneWords.filter(({ isChrome }) => isChrome)

    expect(chromeWords.map(({ id }) => id)).toEqual(['lesson-1-1'])
    expect(chromeWords.filter(isDrawn)).toEqual([])
  })

  it('draws two words of band 1 with one es gloss and different definitions', () => {
    const history = bandOneWords.filter(({ gloss }) => gloss === 'historia').filter(isDrawn)

    expect(new Set(history.map(({ definition }) => definition)).size).toBe(2)
  })
})

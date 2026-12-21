import { type Band, type FrameToken, isUnitLemma, type PlacementWord } from '@mygame/domain'
import { Client } from 'pg'
import { beforeAll, describe, expect, it } from 'vitest'
import { readJsonLessonLibrary } from '#content/infrastructure/json/readJsonLessonLibrary'
import { readLessonContentFiles } from '#content/infrastructure/json/readLessonContentFiles'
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

const cardWordsOf = (
  tokens: ReadonlyArray<FrameToken> | undefined,
): ReadonlyArray<readonly [string, string]> =>
  (tokens ?? []).flatMap(({ text, wordId }) => (wordId === null ? [] : [[text, wordId] as const]))

describe('the lessons of the record content', () => {
  const library = readJsonLessonLibrary(recordContent)

  it('teach six words in one lesson, one more than a recognition offers', () => {
    expect(library.lessonOf('lesson-3')?.words).toHaveLength(6)
  })

  it('hold a lesson of units alone', () => {
    const unitLessons = library
      .lessons()
      .filter(({ words }) => words.every(({ acceptedForms: [lemma] }) => isUnitLemma(lemma)))

    expect(unitLessons.map(({ id }) => id)).toEqual(['lesson-4'])
  })

  it('read each word of a unit as the unit', () => {
    const unitFrame = library.frameTokensOf('word-62', 'Can you clean up the kitchen?')

    expect(cardWordsOf(unitFrame)).toEqual([
      ['clean', 'word-62'],
      ['up', 'word-62'],
      ['kitchen', 'lesson-2-1'],
    ])
  })

  it('put a work lesson after the day-to-day ones', () => {
    expect(library.lessons().map(({ topic }) => topic)).toEqual([
      'dayToDay',
      'dayToDay',
      'dayToDay',
      'dayToDay',
      'work',
    ])
  })

  it('give a word two later frames, from lessons apart', () => {
    const [, ...laterFrames] = library.lessonOf('lesson-2')?.words[0]?.frames ?? []

    expect(laterFrames.map(({ fromLessonId }) => fromLessonId)).toEqual(['lesson-3', 'lesson-5'])
  })

  it('read a homograph as the card word its word names', () => {
    const namedFrame = library.frameTokensOf('word-48', 'She left with a flower.')

    expect(cardWordsOf(namedFrame)).toEqual([
      ['left', 'word-61'],
      ['flower', 'word-48'],
    ])
  })

  it('read a homograph no word names as no card word', () => {
    const unnamedFrame = library.frameTokensOf('lesson-2-1', 'I left my laptop in the kitchen.')

    expect(cardWordsOf(unnamedFrame)).toEqual([
      ['laptop', 'word-63'],
      ['kitchen', 'lesson-2-1'],
    ])
  })

  it('read a card word outside its card sense as no card word', () => {
    const otherSenseFrame = library.frameTokensOf('word-60', "It's a glass plate.")

    expect(cardWordsOf(otherSenseFrame)).toEqual([['plate', 'word-60']])
  })

  it('teach a word off the list, read in the frame of another word', () => {
    const readingFrame = library.frameTokensOf('lesson-2-1', 'I left my laptop in the kitchen.')

    expect(library.isHeadword('laptop')).toBe(false)
    expect(cardWordsOf(readingFrame)).toContainEqual(['laptop', 'word-63'])
  })

  it('accept a second form of a word', () => {
    const gift = library.lessonOf('lesson-3')?.words.find(({ id }) => id === 'word-53')

    expect(gift?.acceptedForms).toEqual(['gift', 'present'])
  })

  it('end a gapped frame in its gap', () => {
    const [anchor] = library.lessonOf('lesson-3')?.words[0]?.frames ?? []

    expect(anchor?.gappedFrame).toBe('Come home for ____')
  })

  it('link the word of a gap that ends its frame by its place alone', () => {
    const frame = 'Dinner is in the evening'

    expect(library.frameTokensOf('word-64', frame)).toEqual([
      { text: 'Dinner', wordId: 'word-38' },
      { text: ' is in the ', wordId: null },
      { text: 'evening', wordId: 'word-64' },
    ])
  })

  it('list no form of the word whose gap ends its frame', () => {
    const { forms } = readLessonContentFiles(recordContent)

    expect(forms.has('evening')).toBe(false)
  })

  it('leave the gap that ends a frame outside every card word', () => {
    expect(library.frameTokensOf('word-64', 'Dinner is in the ____')).toEqual([
      { text: 'Dinner', wordId: 'word-38' },
      { text: ' is in the ____', wordId: null },
    ])
  })

  it('define a word of a gapped frame with the word the frame asks', () => {
    const [linked] = cardWordsOf(library.frameTokensOf('word-64', 'Dinner is in the ____'))
    const dinner = library.lessonOf('lesson-3')?.words.find(({ id }) => id === linked?.[1])

    expect(dinner?.definition).toBe('the meal you eat in the evening')
  })

  it('teach one word more than a read of Keep going offers', () => {
    const taughtWords = library.lessons().flatMap(({ words }) => words)

    expect(taughtWords).toHaveLength(library.keepGoingTerms().wordsPerRead + 1)
  })

  it('teach one word more than a read of the words to work on shows', () => {
    const taughtWords = library.lessons().flatMap(({ words }) => words)

    expect(taughtWords).toHaveLength(library.wordsToWorkOnTerms().wordsPerRead + 1)
  })

  it('open a second text from a later lesson', () => {
    expect(library.texts().map(({ fromLessonId }) => fromLessonId)).toEqual([
      'lesson-1',
      'lesson-3',
    ])
  })

  it('read a homograph as the card word its text names', () => {
    const namedSentence = library.textTokensOf('text-2', 'My neighbor left after dinner.')

    expect(cardWordsOf(namedSentence)).toEqual([
      ['left', 'word-61'],
      ['dinner', 'word-38'],
    ])
  })

  it('read a word outside its card sense in a text as no card word', () => {
    const otherSenseSentence = library.textTokensOf('text-2', 'Her gift was a glass plate.')

    expect(cardWordsOf(otherSenseSentence)).toEqual([
      ['gift', 'word-53'],
      ['plate', 'word-60'],
    ])
  })
})

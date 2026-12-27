import { createHash } from 'node:crypto'
import { cpSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { BANDS, isUnitLemma, type LessonLibrary, type ShelvedLesson } from '@mygame/domain'
import { afterEach, describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { readJsonLessonLibrary } from './readJsonLessonLibrary'
import { shippedCurriculum } from './shippedCurriculum.testSupport'

const shippedContent = apiPackagePath('content/')

const lessonsDocument = apiPackagePath('../../docs/setting/lessons.md')

type TableWord = {
  readonly lemma: string
  readonly frame: string
  readonly gappedFrame: string
  readonly gloss: string
}

const lessonOneTable = (): ReadonlyArray<TableWord> => {
  const section = readFileSync(lessonsDocument, 'utf8').split('## Lesson 1')[1] ?? ''
  const table = section.split('\n\n').find((block) => block.startsWith('| Lemma')) ?? ''
  return table
    .split('\n')
    .slice(2)
    .map((row) => row.split('|').map((cell) => cell.trim()))
    .map(([, lemma = '', , , frame = '', gappedFrame = '', gloss = '']) => ({
      lemma,
      frame,
      gappedFrame,
      gloss,
    }))
}

const copies: Array<string> = []

const contentCopy = (): string => {
  const directory = mkdtempSync(join(tmpdir(), 'mygame-lessons-'))
  copies.push(directory)
  cpSync(shippedContent, directory, { recursive: true })
  return directory
}

const lessonsFile = (directory: string, file: string): string => join(directory, 'lessons', file)

const readJson = (directory: string, file: string): Record<string, unknown> =>
  JSON.parse(readFileSync(lessonsFile(directory, file), 'utf8'))

const writeJson = (directory: string, file: string, value: unknown): void => {
  writeFileSync(lessonsFile(directory, file), JSON.stringify(value))
}

const lessonOneTerms = {
  theme: 'A day in town',
  wordIds: ['lesson-1-1'],
}

const contentOfLessons = (lessonIds: ReadonlyArray<string>): string => {
  const directory = contentCopy()
  for (const id of lessonIds) {
    writeJson(directory, `${id}.json`, { id, ...lessonOneTerms })
  }
  writeJson(directory, 'curriculum.json', {
    chromeLessonCount: 1,
    lessonIds,
    keepGoing: { wordsPerRead: 10, secondsBeforeDue: 86_400 },
    keptSecondsBeforeDue: 28_800,
    wordsToWorkOn: { misses: 2, lastReviews: 6, wordsPerRead: 10 },
    feedbackBudget: { requestsPerPlayer: 20, requestsPerGame: 30 },
    callBudget: { callsPerPlayer: 4, callsPerGame: 6 },
  })
  return directory
}

const contentWithLessonOf = (entry: Readonly<Record<string, unknown>>): string => {
  const directory = contentCopy()
  const lexicon: unknown = JSON.parse(readFileSync(lessonsFile(directory, 'words.json'), 'utf8'))
  writeJson(directory, 'words.json', [...(lexicon as ReadonlyArray<unknown>), entry])
  writeJson(directory, 'lesson-17.json', {
    id: 'lesson-17',
    ...lessonOneTerms,
    wordIds: [entry.id],
  })
  const curriculum = readJson(directory, 'curriculum.json')
  writeJson(directory, 'curriculum.json', {
    ...curriculum,
    lessonIds: [...(curriculum.lessonIds as ReadonlyArray<string>), 'lesson-17'],
  })
  return directory
}

const contentWithBandLessonOf = (lemma: string): string =>
  contentWithLessonOf({
    id: 'band-lesson-word',
    lemma,
    partOfSpeech: 'verb',
    frames: [{ frame: `I ${lemma} it.`, gappedFrame: 'I ____ it.' }],
    gloss: { es: 'decir' },
    definition: 'to speak words',
  })

const contentWithUnitLesson = (): string =>
  contentWithLessonOf({
    id: 'unit-lesson-word',
    lemma: 'give up',
    partOfSpeech: 'verb',
    frames: [{ frame: 'She will not give up.', gappedFrame: 'She will not ____ ____.' }],
    gloss: { es: 'rendirse' },
    definition: 'to stop trying',
    source: 'phave',
  })

const deployFrame = 'They deployed it.'

const workLessonCatalog = (): LessonLibrary =>
  readJsonLessonLibrary(
    contentWithLessonOf({
      id: 'work-lesson-word',
      lemma: 'deploy',
      partOfSpeech: 'verb',
      frames: [{ frame: deployFrame, gappedFrame: 'They ____ it.' }],
      gloss: { es: 'desplegar' },
      definition: 'to put a new program where people use it',
      isOffList: true,
      source: 'work',
      inflectedForms: ['deploys', 'deployed', 'deploying'],
    }),
  )

afterEach(() => {
  for (const directory of copies.splice(0)) {
    rmSync(directory, { recursive: true, force: true })
  }
})

describe('readJsonLessonLibrary', () => {
  it('budgets 20 sentence checks a player and 30 in all from the curriculum', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.feedbackBudget()).toEqual({ requestsPerPlayer: 20, requestsPerGame: 30 })
  })

  it('budgets 4 calls a player and 6 in all from the curriculum', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.callBudget()).toEqual({ callsPerPlayer: 4, callsPerGame: 6 })
  })

  it('keeps a word for its review from 8 hours before it is due', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.keptSecondsBeforeDue()).toBe(28_800)
  })

  it('reads the words to work on as two misses in six reviews, ten words a read', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.wordsToWorkOnTerms()).toEqual({ misses: 2, lastReviews: 6, wordsPerRead: 10 })
  })

  it('places no chrome lesson in a band', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.bandOfLesson('lesson-1')).toBeUndefined()
  })

  it('places a lesson after the chrome lessons in the band of its rank', () => {
    const catalog = readJsonLessonLibrary(contentWithBandLessonOf('say'))

    expect(catalog.bandOfLesson('lesson-17')).toBe(1)
  })

  it('places a lesson of ranks past 1 000 in the second band', () => {
    const catalog = readJsonLessonLibrary(contentWithBandLessonOf('difficulty'))

    expect(catalog.bandOfLesson('lesson-17')).toBe(2)
  })

  it('places a capitalized lemma in the band of its rank', () => {
    const catalog = readJsonLessonLibrary(contentWithBandLessonOf('TRUE'))

    expect(catalog.bandOfLesson('lesson-17')).toBe(1)
  })

  it('holds a capitalized lemma of the list under its lowercase headword', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.wordsOfBand(3)).toContainEqual({ headword: 'false', isChrome: false })
  })

  it('answers no band for a unit lesson', () => {
    const catalog = readJsonLessonLibrary(contentWithUnitLesson())

    expect(catalog.bandOfLesson('lesson-17')).toBeUndefined()
  })

  it('answers no band for a work lesson', () => {
    expect(workLessonCatalog().bandOfLesson('lesson-17')).toBeUndefined()
  })

  it('reads an inflected form of an off-list word as that word', () => {
    const tokens = workLessonCatalog().frameTokensOf('work-lesson-word', deployFrame)

    expect(tokens).toContainEqual({ text: 'deployed', wordId: 'work-lesson-word' })
  })

  it('never accepts an inflected form of an off-list word as a typed answer', () => {
    expect(workLessonCatalog().lessonOfWord('work-lesson-word')?.words[0]?.acceptedForms).toEqual([
      'deploy',
    ])
  })

  it('refuses a band lesson that teaches no word of the list', () => {
    const directory = contentWithBandLessonOf('zzz')

    expect(() => readJsonLessonLibrary(directory)).toThrow(
      'Lesson lesson-17 teaches no word of the list',
    )
  })

  it('counts the words of each band as the list ranks them, leaving the frame words out', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(BANDS.map((band) => catalog.wordsOfBand(band).length)).toEqual([941, 1000, 809])
  })

  it("marks the chrome lessons' words, whatever their band", () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(
      BANDS.map((band) => catalog.wordsOfBand(band).filter(({ isChrome }) => !isChrome).length),
    ).toEqual([875, 989, 806])
  })

  it('holds a word no lesson teaches yet in its band', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.wordsOfBand(1)).toContainEqual({ headword: 'say', isChrome: false })
  })

  it('leaves a frame word out of its band', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.wordsOfBand(1).map(({ headword }) => headword)).not.toContain('the')
  })

  it("offers as band 1's placement words the lexicon's band 1 entries", () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.placementWordsOf(1)).toContainEqual({
      id: 'lesson-1-1',
      headword: 'home',
      word: 'home',
      gloss: 'hogar',
      definition: 'the place where you live',
      isChrome: true,
    })
  })

  it('answers that only band 1 has lessons in the shipped curriculum', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(BANDS.map((band) => catalog.hasLessons(band))).toEqual([true, false, false])
  })

  it('marks every word of a band lesson as a placement word outside the chrome', () => {
    const catalog = readJsonLessonLibrary(shippedContent)
    const bandLessonWordIds = catalog
      .lessons()
      .slice(16)
      .filter(({ id }) => catalog.bandOfLesson(id) !== undefined)
      .flatMap(({ words }) => words.map(({ id }) => id))

    expect(
      catalog
        .placementWordsOf(1)
        .filter(({ isChrome }) => !isChrome)
        .map(({ id }) => id),
    ).toEqual(expect.arrayContaining(bandLessonWordIds))
  })

  it('offers no off-list word for placement', () => {
    const directory = contentCopy()
    const lexicon = JSON.parse(readFileSync(lessonsFile(directory, 'words.json'), 'utf8'))
    const offList = {
      id: 'off-list-word',
      lemma: 'upgrade',
      partOfSpeech: 'noun',
      frames: [{ frame: 'The upgrade is done.', gappedFrame: 'The ____ is done.' }],
      gloss: { es: 'mejora' },
      isOffList: true,
    }
    writeJson(directory, 'words.json', [...lexicon, offList])
    const catalog = readJsonLessonLibrary(directory)
    const offered = BANDS.flatMap((band) => catalog.placementWordsOf(band))

    expect(offered.map(({ id }) => id)).not.toContain('off-list-word')
  })

  it('offers no multi-word unit for placement in any band', () => {
    const catalog = readJsonLessonLibrary(shippedContent)
    const offered = BANDS.flatMap((band) => catalog.placementWordsOf(band))

    expect(offered.filter(({ word }) => isUnitLemma(word))).toEqual([])
  })

  it('offers no frame word for placement', () => {
    const directory = contentCopy()
    const lexicon = JSON.parse(readFileSync(lessonsFile(directory, 'words.json'), 'utf8'))
    const frameWord = {
      id: 'frame-word',
      lemma: 'the',
      partOfSpeech: 'adjective',
      frames: [{ frame: 'I see the town.', gappedFrame: 'I see ____ town.' }],
      gloss: { es: 'el' },
    }
    writeJson(directory, 'words.json', [...lexicon, frameWord])
    const catalog = readJsonLessonLibrary(directory)

    expect(catalog.placementWordsOf(1).map(({ id }) => id)).not.toContain('frame-word')
  })

  it('offers no lexicon entry without an es gloss for placement', () => {
    const directory = contentCopy()
    const lexicon = JSON.parse(readFileSync(lessonsFile(directory, 'words.json'), 'utf8'))
    const untaught = {
      id: 'untaught-word',
      lemma: 'say',
      partOfSpeech: 'verb',
      frames: [{ frame: 'I say it.', gappedFrame: 'I ____ it.' }],
      gloss: {},
    }
    writeJson(directory, 'words.json', [...lexicon, untaught])
    const catalog = readJsonLessonLibrary(directory)

    expect(catalog.placementWordsOf(1).map(({ id }) => id)).not.toContain('untaught-word')
  })

  it('reads lesson 1 as the lessons table of the setting writes it, row for row', () => {
    const lesson = readJsonLessonLibrary(shippedContent).lessonOf('lesson-1')

    expect(
      lesson?.words.map(({ acceptedForms, frames: [anchor], gloss }) => ({
        lemma: acceptedForms[0],
        ...anchor,
        gloss,
      })),
    ).toEqual(lessonOneTable())
  })

  it('reads lesson 1 as its id, its theme, its topic and its words alone', () => {
    const lesson = readJsonLessonLibrary(shippedContent).lessonOf('lesson-1')

    expect({ ...lesson, words: undefined }).toEqual({
      id: 'lesson-1',
      theme: 'At home and at work',
      topic: 'dayToDay',
      words: undefined,
    })
  })

  it('puts every lesson from the first work lesson on under work, and each one before it under dayToDay', () => {
    const lessons = readJsonLessonLibrary(shippedContent).lessons()
    const idsOf = (topic: ShelvedLesson['topic']): ReadonlyArray<string> =>
      lessons.filter((lesson) => lesson.topic === topic).map(({ id }) => id)

    expect(idsOf('dayToDay')).toEqual(shippedCurriculum.lessonIds.slice(0, 67))
    expect(idsOf('work')).toEqual(shippedCurriculum.lessonIds.slice(67))
  })

  it('puts every lesson under dayToDay in a curriculum with no work lesson', () => {
    const lessons = readJsonLessonLibrary(contentOfLessons(['lesson-b', 'lesson-a'])).lessons()

    expect(lessons.map(({ topic }) => topic)).toEqual(['dayToDay', 'dayToDay'])
  })

  it('names every word by an opaque id, never its lemma', () => {
    const lesson = readJsonLessonLibrary(shippedContent).lessonOf('lesson-1')

    expect(lesson?.words.map(({ id }) => id)).toEqual([
      'lesson-1-1',
      'lesson-1-2',
      'lesson-1-3',
      'lesson-1-4',
      'lesson-1-5',
    ])
  })

  it('finds the lesson of a word by its id', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect([catalog.lessonOfWord('lesson-1-5')?.id, catalog.lessonOfWord('food')]).toEqual([
      'lesson-1',
      undefined,
    ])
  })

  it('lists every lesson of the curriculum for the overview, each with the theme its file holds', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.lessons().map(({ id, theme }) => ({ id, theme }))).toEqual(
      shippedCurriculum.lessonIds.map((id) => ({
        id,
        theme: readJson(shippedContent, `${id}.json`).theme,
      })),
    )
  })

  it('loads the lessons the curriculum lists, in its order', () => {
    const directory = contentOfLessons(['lesson-b', 'lesson-a'])

    expect(
      readJsonLessonLibrary(directory)
        .lessons()
        .map(({ id }) => id),
    ).toEqual(['lesson-b', 'lesson-a'])
  })

  it('accepts the further forms the lexicon lists for a typed answer', () => {
    const directory = contentCopy()
    const [home, ...others] = readJson(directory, 'words.json') as unknown as Array<object>
    writeJson(directory, 'words.json', [{ ...home, acceptedForms: ['homes'] }, ...others])

    expect(
      readJsonLessonLibrary(directory).lessonOfWord('lesson-1-1')?.words[0]?.acceptedForms,
    ).toEqual(['home', 'homes'])
  })

  it("carries a word's frames in the lexicon's order, each later one with its lesson", () => {
    const directory = contentCopy()
    const [home, ...others] = readJson(directory, 'words.json') as unknown as Array<object>
    const frames = [
      { frame: 'This is my home.', gappedFrame: 'This is my ____.' },
      { frame: 'We are at home.', gappedFrame: 'We are at ____.', fromLessonId: 'lesson-3' },
      { frame: 'My home is new.', gappedFrame: 'My ____ is new.', fromLessonId: 'lesson-2' },
    ]
    writeJson(directory, 'words.json', [{ ...home, frames }, ...others])

    expect(readJsonLessonLibrary(directory).lessonOfWord('lesson-1-1')?.words[0]?.frames).toEqual(
      frames,
    )
  })

  it('reads a headword of the NGSL 1.2 list whatever its case', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(['foot', 'House', 'i', 'scool', 'wok'].map((word) => catalog.isHeadword(word))).toEqual([
      true,
      true,
      true,
      false,
      false,
    ])
  })

  it('ships the NGSL 1.2 list unchanged from its source', () => {
    const list = readFileSync(lessonsFile(shippedContent, 'ngsl-1.2.csv'))

    expect(createHash('sha256').update(list).digest('hex')).toBe(
      '2098bab8955a120a9766c6282a51d7d578c6cb0a7d946600d2ffb73ba25a0b44',
    )
  })

  it('fails start-up on a malformed lesson file', () => {
    const directory = contentCopy()
    const [lessonId] = readJson(directory, 'curriculum.json').lessonIds as Array<string>
    const lessonFile = lessonsFile(directory, `${lessonId}.json`)
    writeFileSync(
      lessonFile,
      JSON.stringify({ ...readJson(directory, `${lessonId}.json`), cost: 0 }),
    )

    expect(() => readJsonLessonLibrary(directory)).toThrow(`${lessonFile} is malformed`)
  })

  it('fails start-up on a lesson file whose id is not the one the curriculum lists', () => {
    const directory = contentOfLessons(['lesson-a'])
    writeJson(directory, 'lesson-a.json', { id: 'lesson-b', ...lessonOneTerms })

    expect(() => readJsonLessonLibrary(directory)).toThrow(/lesson-a\.json is malformed/)
  })

  it('fails start-up on a malformed curriculum', () => {
    const directory = contentCopy()
    writeJson(directory, 'curriculum.json', { lessonIds: [] })

    expect(() => readJsonLessonLibrary(directory)).toThrow(/curriculum\.json is malformed/)
  })

  it('fails start-up on a malformed lexicon', () => {
    const directory = contentCopy()
    writeJson(directory, 'words.json', [{ id: 'lesson-1-1' }])

    expect(() => readJsonLessonLibrary(directory)).toThrow(/words\.json is malformed/)
  })

  it('fails start-up on a lesson word the lexicon lacks', () => {
    const directory = contentOfLessons(['lesson-a'])
    writeJson(directory, 'lesson-a.json', {
      id: 'lesson-a',
      ...lessonOneTerms,
      wordIds: ['word-0'],
    })

    expect(() => readJsonLessonLibrary(directory)).toThrow(/lesson-a\.json is malformed/)
  })

  it('fails start-up on a taught word without its es gloss', () => {
    const directory = contentCopy()
    const [home, ...others] = readJson(directory, 'words.json') as unknown as Array<object>
    writeJson(directory, 'words.json', [{ ...home, gloss: {} }, ...others])

    expect(() => readJsonLessonLibrary(directory)).toThrow(
      'Word lesson-1-1 of lesson lesson-1 has no es gloss',
    )
  })

  it('fails start-up on a taught word without its definition', () => {
    const directory = contentCopy()
    const [home, ...others] = readJson(directory, 'words.json') as unknown as Array<object>
    const { definition: _, ...withoutDefinition } = home as { readonly definition: string }
    writeJson(directory, 'words.json', [withoutDefinition, ...others])

    expect(() => readJsonLessonLibrary(directory)).toThrow(
      'Word lesson-1-1 of lesson lesson-1 has no definition',
    )
  })

  it("carries each word's definition from the lexicon", () => {
    const lesson = readJsonLessonLibrary(shippedContent).lessonOf('lesson-1')

    expect(lesson?.words[0]?.definition).toBe('the place where you live')
  })

  it('lists as chrome lessons the first lessons the curriculum counts as chrome', () => {
    const catalog = readJsonLessonLibrary(shippedContent)

    expect(catalog.chromeLessons().map(({ id }) => id)).toEqual(
      catalog
        .lessons()
        .slice(0, shippedCurriculum.chromeLessonCount)
        .map(({ id }) => id),
    )
  })

  it('fails start-up on a malformed row of the NGSL 1.2 list', () => {
    const directory = contentCopy()
    const listFile = lessonsFile(directory, 'ngsl-1.2.csv')
    writeFileSync(listFile, `${readFileSync(listFile, 'utf8')}broken row\r\n`)

    expect(() => readJsonLessonLibrary(directory)).toThrow(/ngsl-1\.2\.csv is malformed/)
  })

  it('fails start-up on a rank of the NGSL 1.2 list past the third band', () => {
    const directory = contentCopy()
    const listFile = lessonsFile(directory, 'ngsl-1.2.csv')
    writeFileSync(listFile, `${readFileSync(listFile, 'utf8')}zeppelin,3001,1.00,1\r\n`)

    expect(() => readJsonLessonLibrary(directory)).toThrow(
      'Headword zeppelin ranks 3001, past the last band of ngsl-1.2.csv',
    )
  })
})

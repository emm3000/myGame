import { describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import type { LexiconEntry } from '../../infrastructure/json/readLessonContentFiles'
import {
  contentOf,
  entryOf,
  lessonOneFrameWords,
  lessonOneLexicon,
  structureOf,
} from '../contentGate.testSupport'
import { readGateContent } from '../readGateContent'
import { checkOrder } from './checkOrder'

const shippedContent = apiPackagePath('content/')

const frameWordRanks = [...contentOf().ranks].filter(([, rank]) => rank <= 23)

const chromeRanks = lessonOneLexicon.flatMap(({ lemma }) => {
  const rank = contentOf().ranks.get(lemma)
  return rank === undefined ? [] : [[lemma, rank] as const]
})

const bandWords = (prefix: string, firstRank: number, count: number) =>
  Array.from({ length: count }, (_, index) => [`${prefix}${index + 1}`, firstRank + index] as const)

const cardOf = (lemma: string): LexiconEntry => entryOf(`id-${lemma}`, lemma, `${lemma}.`)

const bandLessons = (
  bandOne: number,
  bandTwo: number,
  lessons: ReadonlyArray<ReadonlyArray<string>>,
  extraEntries: ReadonlyArray<LexiconEntry> = [],
) => {
  const words = [...bandWords('b', 501, bandOne), ...bandWords('d', 1001, bandTwo)]
  return contentOf({
    ranks: new Map([...frameWordRanks, ...chromeRanks, ...words]),
    lexicon: [
      ...lessonOneLexicon,
      ...words
        .filter(([lemma]) => !extraEntries.some((entry) => entry.lemma === lemma))
        .map(([lemma]) => cardOf(lemma)),
      ...extraEntries,
    ],
    lessons: [
      ['lesson-1', lessonOneLexicon.map(({ id }) => id)],
      ...lessons.map(
        (lemmas, index) => [`lesson-${index + 2}`, lemmas.map((lemma) => `id-${lemma}`)] as const,
      ),
    ],
  })
}

const unitPartsOfSpeech = { phave: 'verb', phrase: 'phrase', work: 'verb' } as const

const unitOf = (lemma: string, source: 'phave' | 'phrase' | 'work' = 'phrase'): LexiconEntry =>
  entryOf(`id-${lemma}`, lemma, `${lemma}.`, { source, partOfSpeech: unitPartsOfSpeech[source] })

const workWordOf = (lemma: string, extra: Partial<LexiconEntry> = {}): LexiconEntry =>
  entryOf(`id-${lemma}`, lemma, `${lemma}.`, { source: 'work', ...extra })

const offListWorkWordOf = (lemma: string): LexiconEntry => workWordOf(lemma, { isOffList: true })

const workWords = [
  offListWorkWordOf('deadline'),
  offListWorkWordOf('bug'),
  offListWorkWordOf('deploy'),
  workWordOf('d1'),
  workWordOf('d2'),
  workWordOf('b1'),
]

const workLesson = ['deadline', 'bug', 'deploy', 'd1', 'd2']

const readyLemmas = [
  'work on',
  'home at',
  'food for',
  'money on',
  'school at',
  'work at',
  'home for',
  'food on',
  'money at',
  'school for',
]

const readyUnits = readyLemmas.map((lemma) => unitOf(lemma))

const bandLessonRun = (first: number, count: number): ReadonlyArray<ReadonlyArray<string>> =>
  Array.from({ length: count }, (_, lesson) =>
    Array.from({ length: 5 }, (_, word) => `b${first + lesson * 5 + word}`),
  )

describe('content gate check 2, the order holds', () => {
  it('passes the shipped curriculum', () => {
    expect(checkOrder(readGateContent(shippedContent))).toEqual([])
  })

  it('passes a band lesson holding the head word and four words of the window', () => {
    expect(checkOrder(bandLessons(40, 0, [['b1', 'b2', 'b3', 'b4', 'b30']]))).toEqual([])
  })

  it('fails a band lesson without the lowest-ranked untaught card word of its band', () => {
    expect(checkOrder(bandLessons(40, 0, [['b2', 'b3', 'b4', 'b5', 'b6']]))).toEqual([
      'lesson-2: does not hold b1, the lowest-ranked untaught card word of band 1',
    ])
  })

  it('fails a word outside the 30 lowest-ranked untaught card words of its band', () => {
    expect(checkOrder(bandLessons(40, 0, [['b1', 'b2', 'b3', 'b4', 'b31']]))).toEqual([
      'lesson-2: b31 is not among the 30 lowest-ranked untaught card words of band 1',
    ])
  })

  it('fails a band lesson of other than 5 card words', () => {
    expect(checkOrder(bandLessons(40, 0, [['b1', 'b2', 'b3', 'b4']]))).toEqual([
      'lesson-2: teaches 4 card words, not 5',
    ])
  })

  it('passes a band last lesson that takes every one of its fewer than 10 untaught words', () => {
    const lessons = [
      ['b1', 'b2', 'b3', 'b4', 'b5'],
      ['b6', 'b7', 'b8', 'b9', 'b10', 'b11', 'b12'],
    ]

    expect(checkOrder(bandLessons(12, 0, lessons))).toEqual([])
  })

  it('fails a band last lesson that leaves some of its fewer than 10 untaught words', () => {
    const lessons = [
      ['b1', 'b2', 'b3', 'b4', 'b5'],
      ['b6', 'b7', 'b8', 'b9', 'b10'],
    ]

    expect(checkOrder(bandLessons(12, 0, lessons))).toEqual([
      'lesson-3: teaches 5 card words, not 7',
    ])
  })

  it('passes band 2 once band 1 is taught', () => {
    const lessons = [
      ['b1', 'b2', 'b3', 'b4', 'b5'],
      ['d1', 'd2', 'd3', 'd4', 'd5'],
    ]

    expect(checkOrder(bandLessons(5, 10, lessons))).toEqual([])
  })

  it('fails a band 2 word taught before band 1 is', () => {
    expect(checkOrder(bandLessons(40, 10, [['b1', 'b2', 'b3', 'b4', 'd1']]))).toEqual([
      'lesson-2: d1 is not among the 30 lowest-ranked untaught card words of band 1',
    ])
  })

  it('fails an off-list word outside a work lesson', () => {
    const password = entryOf('id-password', 'password', 'password.', { isOffList: true })

    expect(
      checkOrder(bandLessons(40, 0, [['b1', 'b2', 'b3', 'b4', 'password']], [password])),
    ).toEqual(['lesson-2: password is off-list, which only a work lesson teaches'])
  })

  it('passes a work lesson of 5 work words, off-list or of any band', () => {
    expect(checkOrder(bandLessons(40, 10, [workLesson], workWords))).toEqual([])
  })

  it('fails a work lesson of other than 5 work words', () => {
    expect(checkOrder(bandLessons(40, 10, [workLesson.slice(0, 4)], workWords))).toEqual([
      'lesson-2: teaches 4 work words, not 5',
    ])
  })

  it('fails a lesson that mixes work words with words of the order', () => {
    const lessons = [['deadline', 'bug', 'deploy', 'd1', 'b2']]

    expect(checkOrder(bandLessons(40, 10, lessons, workWords))).toEqual([
      'lesson-2: mixes work words with words of the order',
    ])
  })

  it('takes a work word that an earlier work lesson teaches out of its band window', () => {
    const lessons = [
      ['deadline', 'bug', 'deploy', 'd1', 'b1'],
      ['b2', 'b3', 'b4', 'b5', 'b6'],
    ]

    expect(checkOrder(bandLessons(40, 10, lessons, workWords))).toEqual([])
  })

  it('fails a work word taught by a chrome lesson', () => {
    const deadline = offListWorkWordOf('deadline')
    const content = contentOf({
      lexicon: [...lessonOneLexicon, deadline],
      lessons: [['lesson-1', [...lessonOneLexicon.map(({ id }) => id), deadline.id]]],
    })

    expect(checkOrder(content)).toEqual([
      'lesson-1: teaches the work word deadline, which no chrome lesson teaches',
    ])
  })

  it('fails an off-list word taught by a chrome lesson', () => {
    const password = entryOf('id-password', 'password', 'password.', { isOffList: true })
    const content = contentOf({
      lexicon: [...lessonOneLexicon, password],
      lessons: [['lesson-1', [...lessonOneLexicon.map(({ id }) => id), password.id]]],
    })

    expect(checkOrder(content)).toEqual([
      'lesson-1: password is off-list, which only a work lesson teaches',
    ])
  })

  it('fails a lesson after every band is taught', () => {
    const lessons = [['b1', 'b2', 'b3', 'b4', 'b5'], ['b1']]

    expect(checkOrder(bandLessons(5, 0, lessons))).toEqual([
      'lesson-3: comes after every band is taught',
    ])
  })

  it('fails a chrome count above the lessons the curriculum lists', () => {
    expect(checkOrder(contentOf({ chromeLessonCount: 2 }))).toEqual([
      'curriculum counts 2 chrome lessons but lists 1 lesson',
    ])
  })
  it('passes a unit lesson of five ready units', () => {
    expect(checkOrder(bandLessons(40, 0, [readyLemmas.slice(0, 5)], readyUnits))).toEqual([])
  })

  it('passes a unit lesson of nine ready units', () => {
    expect(checkOrder(bandLessons(40, 0, [readyLemmas.slice(0, 9)], readyUnits))).toEqual([])
  })

  it('fails a unit lesson of fewer than five units', () => {
    expect(checkOrder(bandLessons(40, 0, [readyLemmas.slice(0, 4)], readyUnits))).toEqual([
      'lesson-2: teaches 4 units, not 5 to 9',
    ])
  })

  it('fails a unit lesson of more than nine units', () => {
    expect(checkOrder(bandLessons(40, 0, [readyLemmas], readyUnits))).toEqual([
      'lesson-2: teaches 10 units, not 5 to 9',
    ])
  })

  it('fails a unit taught by a chrome lesson', () => {
    const content = contentOf({
      lexicon: [...lessonOneLexicon, ...readyUnits],
      lessons: [['lesson-1', [...lessonOneLexicon.map(({ id }) => id), 'id-work on']]],
    })

    expect(checkOrder(content)).toEqual([
      'lesson-1: teaches the multi-word unit work on, which no chrome lesson teaches',
    ])
  })

  it('fails a lesson that mixes a unit and a single word', () => {
    expect(
      checkOrder(bandLessons(40, 0, [['b1', 'b2', 'b3', 'b4', 'work on']], readyUnits)),
    ).toEqual(['lesson-2: mixes multi-word units with single words'])
  })

  it('fails a unit no earlier lesson makes ready', () => {
    const unready = unitOf('b1 on')
    const lessons = [
      ['b1 on', ...readyLemmas.slice(0, 4)],
      ['b1', 'b2', 'b3', 'b4', 'b5'],
    ]

    expect(checkOrder(bandLessons(40, 0, lessons, [...readyUnits, unready]))).toEqual([
      'lesson-2: b1 on holds b1, a word no earlier lesson teaches',
    ])
  })

  it('passes a unit whose card word an earlier band lesson teaches', () => {
    const ready = unitOf('b1 on')
    const lessons = [
      ['b1', 'b2', 'b3', 'b4', 'b5'],
      ['b1 on', ...readyLemmas.slice(0, 4)],
    ]

    expect(checkOrder(bandLessons(40, 0, lessons, [...readyUnits, ready]))).toEqual([])
  })

  it('fails a unit holding a frame word admitted after its lesson', () => {
    const workUp = unitOf('work up')
    const lessons = [
      ['work up', ...readyLemmas.slice(1, 5)],
      ['b1', 'b2', 'b3', 'b4', 'b5'],
    ]
    const content = bandLessons(40, 0, lessons, [...readyUnits, workUp])
    const structures = [
      structureOf('lesson-1', lessonOneFrameWords),
      structureOf('lesson-3', ['up']),
    ]

    expect(checkOrder({ ...content, grammar: { ...content.grammar, structures } })).toEqual([
      'lesson-2: work up holds up, a frame word admitted after lesson-2',
    ])
  })

  it('fails two phrasal verbs of one lesson that share their verb', () => {
    const units = [
      unitOf('work on', 'phave'),
      unitOf('work at', 'phave'),
      ...readyUnits.slice(1, 5),
    ]
    const lessons = [['work on', 'work at', ...readyLemmas.slice(1, 4)]]

    expect(checkOrder(bandLessons(40, 0, lessons, units))).toEqual([
      'lesson-2: the phrasal verbs work on and work at share their verb work',
    ])
  })

  it('fails a work unit and a phrasal verb of one lesson that share their verb', () => {
    const units = [unitOf('work on', 'phave'), unitOf('work at', 'work'), ...readyUnits.slice(1, 5)]
    const lessons = [['work on', 'work at', ...readyLemmas.slice(1, 4)]]

    expect(checkOrder(bandLessons(40, 0, lessons, units))).toEqual([
      'lesson-2: the phrasal verbs work on and work at share their verb work',
    ])
  })

  it('passes a phrasal verb and a phrase that share their first word', () => {
    const units = [unitOf('work on', 'phave'), unitOf('work at'), ...readyUnits.slice(1, 5)]
    const lessons = [['work on', 'work at', ...readyLemmas.slice(1, 4)]]

    expect(checkOrder(bandLessons(40, 0, lessons, units))).toEqual([])
  })

  it('fails a unit lesson 1 lesson after another', () => {
    const lessons = [readyLemmas.slice(0, 5), ...bandLessonRun(1, 1), readyLemmas.slice(5)]

    expect(checkOrder(bandLessons(40, 0, lessons, readyUnits))).toEqual([
      'lesson-4: comes 1 lesson after the unit lesson lesson-2, not at least 2',
    ])
  })

  it('passes a unit lesson 2 lessons after another', () => {
    const lessons = [readyLemmas.slice(0, 5), ...bandLessonRun(1, 2), readyLemmas.slice(5)]

    expect(checkOrder(bandLessons(40, 0, lessons, readyUnits))).toEqual([])
  })
})

const spokenLessons = (
  lessons: ReadonlyArray<ReadonlyArray<string>>,
  spokenRanks: ReadonlyArray<readonly [string, number]>,
) => ({ ...bandLessons(300, 10, lessons), spokenRanks: new Map(spokenRanks) })

const lessonFortyEightOf = (lemmas: ReadonlyArray<string>) => [...bandLessonRun(1, 46), lemmas]

describe('content gate check 2, band lessons in NGSL-Spoken order from lesson 48', () => {
  it('keeps the NGSL order through lesson 47', () => {
    const lessons = [...bandLessonRun(1, 45), ['b226', 'b227', 'b228', 'b229', 'b230']]

    expect(checkOrder(spokenLessons(lessons, [['b290', 1]]))).toEqual([])
  })

  it('fails a lesson from 48 without the untaught card word of lowest NGSL-Spoken rank', () => {
    const lessons = lessonFortyEightOf(['b231', 'b232', 'b233', 'b234', 'b235'])

    expect(
      checkOrder(
        spokenLessons(lessons, [
          ['b290', 1],
          ['b231', 2],
        ]),
      ),
    ).toEqual(['lesson-48: does not hold b290, the lowest-ranked untaught card word of band 1'])
  })

  it('passes a lesson from 48 holding its head and window by NGSL-Spoken rank', () => {
    const lessons = lessonFortyEightOf(['b290', 'b231', 'b232', 'b233', 'b234'])

    expect(
      checkOrder(
        spokenLessons(lessons, [
          ['b290', 1],
          ['b231', 2],
        ]),
      ),
    ).toEqual([])
  })

  it('draws a card word absent from the spoken list after every listed word, in NGSL order', () => {
    const lastOfWindow = lessonFortyEightOf(['b300', 'b231', 'b232', 'b233', 'b259'])
    const pastWindow = lessonFortyEightOf(['b300', 'b231', 'b232', 'b233', 'b260'])

    expect(
      [lastOfWindow, pastWindow].map((lessons) =>
        checkOrder(spokenLessons(lessons, [['b300', 1]])),
      ),
    ).toEqual([
      [],
      ['lesson-48: b260 is not among the 30 lowest-ranked untaught card words of band 1'],
    ])
  })

  it('keeps a word in its NGSL band whatever its spoken rank', () => {
    const lessons = lessonFortyEightOf(['d1', 'b231', 'b232', 'b233', 'b234'])

    expect(
      checkOrder(
        spokenLessons(lessons, [
          ['d1', 1],
          ['b240', 2],
        ]),
      ),
    ).toEqual([
      'lesson-48: does not hold b240, the lowest-ranked untaught card word of band 1',
      'lesson-48: d1 is not among the 30 lowest-ranked untaught card words of band 1',
    ])
  })
})

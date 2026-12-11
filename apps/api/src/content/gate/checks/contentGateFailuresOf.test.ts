import { cpSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { afterEach, describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { readGateContent } from '../readGateContent'
import { contentGateFailuresOf } from './contentGateFailuresOf'

const shippedContent = apiPackagePath('content/')

type RoundEntry = {
  readonly id: string
  readonly lemma: string
  readonly partOfSpeech: 'noun' | 'verb' | 'adjective'
  readonly frame: string
  readonly gappedFrame: string
  readonly es: string
  readonly definition: string
  readonly source?: 'work' | 'phave'
  readonly isOffList?: true
  readonly inflectedForms?: ReadonlyArray<string>
}

const workLessonEntries: ReadonlyArray<RoundEntry> = [
  {
    id: 'word-331',
    lemma: 'deadline',
    partOfSpeech: 'noun',
    frame: 'The deadline is tomorrow.',
    gappedFrame: 'The ____ is tomorrow.',
    es: 'fecha límite',
    definition: 'the last day or time to finish a piece of work',
    source: 'work',
    isOffList: true,
    inflectedForms: ['deadlines'],
  },
  {
    id: 'word-332',
    lemma: 'bug',
    partOfSpeech: 'noun',
    frame: 'I think this is a bug.',
    gappedFrame: 'I think this is a ____.',
    es: 'error de programa',
    definition: 'a problem in a computer program',
    source: 'work',
    isOffList: true,
    inflectedForms: ['bugs'],
  },
  {
    id: 'word-333',
    lemma: 'deploy',
    partOfSpeech: 'verb',
    frame: 'We deploy every week.',
    gappedFrame: 'We ____ every week.',
    es: 'desplegar',
    definition: 'to put a new program where people can use it',
    source: 'work',
    isOffList: true,
    inflectedForms: ['deploys', 'deployed', 'deploying'],
  },
  {
    id: 'word-334',
    lemma: 'email',
    partOfSpeech: 'noun',
    frame: 'Send me an email.',
    gappedFrame: 'Send me an ____.',
    es: 'correo electrónico',
    definition: 'a message you send from a computer or a phone',
    source: 'work',
  },
  {
    id: 'word-335',
    lemma: 'schedule',
    partOfSpeech: 'noun',
    frame: 'What is on the schedule today?',
    gappedFrame: 'What is on the ____ today?',
    es: 'agenda',
    definition: 'a plan of what will happen and when',
    source: 'work',
  },
]

const bandLessonEntries: ReadonlyArray<RoundEntry> = [
  {
    id: 'word-336',
    lemma: 'real',
    partOfSpeech: 'adjective',
    frame: 'Is this a real bug?',
    gappedFrame: 'Is this a ____ bug?',
    es: 'real',
    definition: 'true, and not only in your mind',
  },
  {
    id: 'word-337',
    lemma: 'reason',
    partOfSpeech: 'noun',
    frame: 'What is the reason for the deadline?',
    gappedFrame: 'What is the ____ for the deadline?',
    es: 'razón',
    definition: 'why something happens',
  },
  {
    id: 'word-338',
    lemma: 'hope',
    partOfSpeech: 'verb',
    frame: 'I hope we can deploy today.',
    gappedFrame: 'I ____ we can deploy today.',
    es: 'esperar',
    definition: 'to want something to happen',
  },
  {
    id: 'word-339',
    lemma: 'easy',
    partOfSpeech: 'adjective',
    frame: 'This email is easy to write.',
    gappedFrame: 'This email is ____ to write.',
    es: 'fácil',
    definition: 'not hard to do',
  },
  {
    id: 'word-340',
    lemma: 'wrong',
    partOfSpeech: 'adjective',
    frame: 'The schedule is wrong.',
    gappedFrame: 'The schedule is ____.',
    es: 'equivocado',
    definition: 'not right or not true',
  },
]

const unitLessonEntries: ReadonlyArray<RoundEntry> = [
  {
    id: 'word-341',
    lemma: 'take over',
    partOfSpeech: 'verb',
    frame: 'Can you take over this work?',
    gappedFrame: 'Can you ____ ____ this work?',
    es: 'hacerse cargo',
    definition: 'to start to do a job that someone else was doing',
    source: 'phave',
  },
  {
    id: 'word-342',
    lemma: 'turn around',
    partOfSpeech: 'verb',
    frame: 'Turn around and look at me.',
    gappedFrame: '____ ____ and look at me.',
    es: 'darse la vuelta',
    definition: 'to move so that you face the other way',
    source: 'phave',
  },
  {
    id: 'word-343',
    lemma: 'look down',
    partOfSpeech: 'verb',
    frame: "Don't look down from there.",
    gappedFrame: "Don't ____ ____ from there.",
    es: 'mirar hacia abajo',
    definition: 'to turn your eyes to a lower place',
    source: 'phave',
  },
  {
    id: 'word-344',
    lemma: 'bring up',
    partOfSpeech: 'verb',
    frame: 'Can you bring up the bug with the team?',
    gappedFrame: 'Can you ____ ____ the bug with the team?',
    es: 'sacar un tema',
    definition: 'to start to talk about something',
    source: 'phave',
  },
  {
    id: 'word-345',
    lemma: 'open up',
    partOfSpeech: 'verb',
    frame: 'They will open up a new office.',
    gappedFrame: 'They will ____ ____ a new office.',
    es: 'abrir',
    definition: 'to start a new business or place',
    source: 'phave',
  },
]

type ShippedEntry = { readonly id: string; readonly frames: ReadonlyArray<unknown> }

const morningId = 'word-267'

const morningLaterFrame = {
  frame: 'They deployed it this morning.',
  gappedFrame: 'They deployed it this ____.',
  fromLessonId: 'lesson-69',
}

const withMorningLaterFrame = (entry: ShippedEntry): ShippedEntry =>
  entry.id === morningId ? { ...entry, frames: [...entry.frames, morningLaterFrame] } : entry

const lexiconEntryOf = ({ frame, gappedFrame, es, ...entry }: RoundEntry) => ({
  ...entry,
  frames: [{ frame, gappedFrame }],
  gloss: { es },
})

const roundLessons = [
  { id: 'lesson-68', theme: 'Work talk', entries: workLessonEntries },
  { id: 'lesson-69', theme: 'At work', entries: bandLessonEntries },
  { id: 'lesson-70', theme: 'Moving on at work', entries: unitLessonEntries },
]

const copies: Array<string> = []

afterEach(() => {
  for (const directory of copies.splice(0)) {
    rmSync(directory, { recursive: true, force: true })
  }
})

const lessonsFile = (directory: string, file: string): string => join(directory, 'lessons', file)

const readLessonsJson = (directory: string, file: string): Record<string, unknown> =>
  JSON.parse(readFileSync(lessonsFile(directory, file), 'utf8'))

const writeLessonsJson = (directory: string, file: string, value: unknown): void => {
  writeFileSync(lessonsFile(directory, file), JSON.stringify(value))
}

const contentWithFirstRound = (): string => {
  const directory = mkdtempSync(join(tmpdir(), 'mygame-round-'))
  copies.push(directory)
  cpSync(shippedContent, directory, { recursive: true })
  const lexicon: ReadonlyArray<ShippedEntry> = JSON.parse(
    readFileSync(lessonsFile(directory, 'words.json'), 'utf8'),
  )
  writeLessonsJson(directory, 'words.json', [
    ...lexicon.map(withMorningLaterFrame),
    ...roundLessons.flatMap(({ entries }) => entries.map(lexiconEntryOf)),
  ])
  for (const { id, theme, entries } of roundLessons) {
    writeLessonsJson(directory, `${id}.json`, {
      id,
      theme,
      durationSeconds: 300,
      requiredSchoolLevel: 1,
      wordIds: entries.map((entry) => entry.id),
    })
  }
  const curriculum = readLessonsJson(directory, 'curriculum.json')
  writeLessonsJson(directory, 'curriculum.json', {
    ...curriculum,
    lessonIds: [
      ...(curriculum.lessonIds as ReadonlyArray<string>),
      ...roundLessons.map(({ id }) => id),
    ],
  })
  return directory
}

describe('the content gate', () => {
  it('passes the first round of ADR 064, a work lesson, a band lesson and a unit lesson', () => {
    expect(contentGateFailuresOf(readGateContent(contentWithFirstRound()))).toEqual([])
  })
})

import { describe, expect, it } from 'vitest'
import { LearnerOverviewSchema } from '../index'

const besideSchool = { shown: 'beside', text: 'escuela', language: 'es' }

const unreadWord = {
  wordId: 'lesson-1-1',
  word: 'school',
  standing: 'notStarted',
  reading: null,
  support: besideSchool,
}

const lessonOne = {
  id: 'lesson-1',
  theme: 'A day in town',
  topic: 'dayToDay',
  isStudied: true,
  isRetained: false,
  words: [
    {
      wordId: 'lesson-1-1',
      word: null,
      standing: 'retained',
      reading: null,
      support: { shown: 'onTap', text: 'the place where you live', language: 'en' },
    },
    {
      wordId: 'lesson-1-2',
      word: 'school',
      standing: 'recognize',
      reading: {
        word: 'school',
        frame: [
          { text: 'We are at ', support: null, isReadWord: false },
          { text: 'school', support: null, isReadWord: true },
          { text: '.', support: null, isReadWord: false },
        ],
      },
      support: besideSchool,
    },
  ],
  enteringWordCount: 0,
}

const overview = (overrides: Record<string, unknown> = {}): Record<string, unknown> => ({
  lessons: [lessonOne],
  texts: [{ id: 'text-1', title: 'A New Course', fromLessonId: 'lesson-31' }],
  bandLines: [{ band: 1, count: 12, total: 875 }],
  learning: { retainedWords: { count: 3, total: 5 } },
  stableWordCount: 12,
  retainedWordCount: 4,
  nextStep: { kind: 'lessonToStudy', lessonId: 'lesson-2', text: null },
  chromePhase: 'scaffold',
  scaffold: 'es',
  scaffoldVersion: 3,
  nextDueAt: '2026-11-10T09:10:00.000Z',
  readAt: '2026-11-10T08:58:00.000Z',
  ...overrides,
})

const overviewOfWord = (word: Record<string, unknown>): Record<string, unknown> =>
  overview({ lessons: [{ ...lessonOne, words: [word] }] })

const isAccepted = (body: Record<string, unknown>): boolean =>
  LearnerOverviewSchema.safeParse(body).success

describe('LearnerOverviewSchema', () => {
  it('parses everything the learner read answers', () => {
    expect(LearnerOverviewSchema.parse(overview())).toEqual(overview())
  })

  it.each(Object.keys(overview()))('refuses an overview without its %s', (field) => {
    const { [field]: _, ...withoutField } = overview()

    expect(isAccepted(withoutField)).toBe(false)
  })

  it('parses each chrome phase', () => {
    expect(
      ['scaffold', 'both', 'english'].map(
        (chromePhase) => LearnerOverviewSchema.parse(overview({ chromePhase })).chromePhase,
      ),
    ).toEqual(['scaffold', 'both', 'english'])
  })

  it('refuses a chrome phase the scaffold does not have', () => {
    expect(isAccepted(overview({ chromePhase: 'spanish' }))).toBe(false)
  })

  it('refuses a scaffold language Townword does not offer', () => {
    expect(isAccepted(overview({ scaffold: 'fr' }))).toBe(false)
  })

  it('refuses a scaffold version that is not a whole number', () => {
    expect(isAccepted(overview({ scaffoldVersion: 1.5 }))).toBe(false)
  })

  it('refuses a band line of a band placement does not know', () => {
    expect(isAccepted(overview({ bandLines: [{ band: 4, count: 0, total: 875 }] }))).toBe(false)
  })

  it('refuses retained words with a total of none', () => {
    expect(isAccepted(overview({ learning: { retainedWords: { count: 0, total: 0 } } }))).toBe(
      false,
    )
  })

  it('refuses a text that does not name its lesson', () => {
    expect(isAccepted(overview({ texts: [{ id: 'text-1', title: 'A New Course' }] }))).toBe(false)
  })

  it('refuses a lesson of a topic the path does not have', () => {
    expect(isAccepted(overview({ lessons: [{ ...lessonOne, topic: 'travel' }] }))).toBe(false)
  })

  it('refuses a text that carries its sentences', () => {
    const texts = [
      {
        id: 'text-1',
        title: 'A New Course',
        fromLessonId: 'lesson-31',
        sentences: [[{ text: 'We are at school.', support: null }]],
      },
    ]

    expect(isAccepted(overview({ texts }))).toBe(false)
  })
})

describe('LearnerOverviewSchema lesson words', () => {
  it('parses a word not read yet', () => {
    expect(isAccepted(overviewOfWord(unreadWord))).toBe(true)
  })

  it('parses a word kept for its review', () => {
    expect(isAccepted(overviewOfWord({ ...unreadWord, standing: 'recall', word: null }))).toBe(true)
  })

  it('refuses a word that does not say whether it is kept for its review', () => {
    const { word: _, ...withoutWord } = unreadWord

    expect(isAccepted(overviewOfWord(withoutWord))).toBe(false)
  })

  it('refuses a key a word does not have', () => {
    expect(isAccepted(overviewOfWord({ ...unreadWord, lemma: 'home' }))).toBe(false)
  })

  it('refuses a standing the lesson path does not have', () => {
    expect(isAccepted(overviewOfWord({ ...unreadWord, standing: 'learned' }))).toBe(false)
  })

  it('refuses a reading without its frame', () => {
    expect(isAccepted(overviewOfWord({ ...unreadWord, reading: { word: 'home' } }))).toBe(false)
  })

  it('refuses a reading whose frame is a plain string', () => {
    const reading = { word: 'school', frame: 'We are at school.' }

    expect(isAccepted(overviewOfWord({ ...unreadWord, reading }))).toBe(false)
  })

  it('refuses a reading whose span does not say whether it is the read word', () => {
    const reading = { word: 'school', frame: [{ text: 'We are at school.', support: null }] }

    expect(isAccepted(overviewOfWord({ ...unreadWord, reading }))).toBe(false)
  })

  it('refuses a word without its support', () => {
    const { support: _, ...withoutSupport } = unreadWord

    expect(isAccepted(overviewOfWord(withoutSupport))).toBe(false)
  })

  it('refuses a support shown neither beside nor on tap', () => {
    const support = { ...besideSchool, shown: 'hidden' }

    expect(isAccepted(overviewOfWord({ ...unreadWord, support }))).toBe(false)
  })

  it('refuses a support in a language Townword does not show', () => {
    const support = { ...besideSchool, language: 'fr' }

    expect(isAccepted(overviewOfWord({ ...unreadWord, support }))).toBe(false)
  })
})

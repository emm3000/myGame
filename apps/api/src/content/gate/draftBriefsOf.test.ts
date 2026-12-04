import type { GrammarContent } from '@mygame/contracts'
import { describe, expect, it } from 'vitest'
import type { LessonOfFiles, LexiconEntry } from '../infrastructure/json/readLessonContentFiles'
import { shippedCurriculum } from '../infrastructure/json/shippedCurriculum.testSupport'
import { draftBriefsOf } from './draftBriefsOf'

const home: LexiconEntry = {
  id: 'word-home',
  lemma: 'home',
  partOfSpeech: 'noun',
  frames: [{ frame: 'This is my home.', gappedFrame: 'This is my ____.' }],
  gloss: { es: 'hogar' },
  definition: 'the place where you live',
}

const school: LexiconEntry = {
  id: 'word-school',
  lemma: 'School',
  partOfSpeech: 'noun',
  frames: [{ frame: 'This is my school.', gappedFrame: 'This is my ____.' }],
  gloss: {},
}

const office: LexiconEntry = {
  id: 'word-office',
  lemma: 'office',
  partOfSpeech: 'noun',
  frames: [{ frame: 'This is my office.', gappedFrame: 'This is my ____.' }],
  gloss: { es: 'oficina' },
}

const goHome: LexiconEntry = {
  id: 'word-go-home',
  lemma: 'go home',
  partOfSpeech: 'phrase',
  source: 'phrase',
  frames: [{ frame: 'I go home.', gappedFrame: 'I ____ ____.' }],
  gloss: {},
}

const park: LexiconEntry = {
  id: 'word-park',
  lemma: 'park',
  partOfSpeech: 'noun',
  frames: [{ frame: 'This is my park.', gappedFrame: 'This is my ____.' }],
  gloss: {},
}

const yard: LexiconEntry = {
  id: 'word-yard',
  lemma: 'yard',
  partOfSpeech: 'noun',
  frames: [{ frame: 'This is my yard.', gappedFrame: 'This is my ____.' }],
  gloss: {},
}

const lessonOf = (id: string, words: ReadonlyArray<LexiconEntry>): LessonOfFiles => ({
  content: {
    id,
    theme: 'A day in town',
    durationSeconds: 300,
    requiredSchoolLevel: 1,
    wordIds: words.map(({ id: wordId }) => wordId),
  },
  words,
})

const structureOf = (
  admittingLessonId: string,
  frameWords: ReadonlyArray<string>,
): GrammarContent['structures'][number] => ({
  name: `structure of ${admittingLessonId}`,
  cefr: 'Pre-A1',
  admittingLessonId,
  frameWords: [...frameWords],
  inflections: [],
})

const grammar: GrammarContent = {
  structures: [
    structureOf('lesson-1', ['this', 'is', 'my']),
    structureOf('lesson-2', ['I']),
    structureOf('lesson-4', ['when']),
  ],
  irregularVerbs: [],
}

const contentOf = (lessons: ReadonlyArray<LessonOfFiles>) => ({
  curriculum: { ...shippedCurriculum, lessonIds: lessons.map(({ content }) => content.id) },
  grammar,
  lessons,
  lexicon: lessons.flatMap(({ words }) => words),
})

const fourLessons = contentOf([
  lessonOf('lesson-1', [home, school]),
  lessonOf('lesson-2', [office]),
  lessonOf('lesson-3', [goHome]),
  lessonOf('lesson-4', [park]),
])

describe('draftBriefsOf', () => {
  it("lists the word's id, lemma, part of speech, gloss, definition and every frame it holds, with the card words taught before its lesson and the frame words admitted at or before it", () => {
    const [brief] = draftBriefsOf(fourLessons, { count: 1, pending: [] })

    expect(brief).toEqual({
      wordId: 'word-home',
      lemma: 'home',
      partOfSpeech: 'noun',
      glossEs: 'hogar',
      definition: 'the place where you live',
      frames: ['This is my home.'],
      fromLessonId: 'lesson-2',
      cardWords: ['home', 'school'],
      frameWords: ['this', 'is', 'my', 'i'],
    })
  })

  it('prints no brief for a word no lesson teaches', () => {
    const untaughtYard = { ...fourLessons, lexicon: [...fourLessons.lexicon, yard] }

    const wordIds = draftBriefsOf(untaughtYard, { count: 10, pending: [] }).map(
      ({ wordId }) => wordId,
    )

    expect(wordIds).not.toContain('word-yard')
  })

  it('prints no brief for a word that already holds the most frames a word may hold', () => {
    const fullSchool: LexiconEntry = {
      ...school,
      frames: [
        ...school.frames,
        { frame: 'This is my school.', gappedFrame: 'This is my ____.', fromLessonId: 'lesson-2' },
        { frame: 'This is my school.', gappedFrame: 'This is my ____.', fromLessonId: 'lesson-4' },
      ],
    }
    const content = contentOf([
      lessonOf('lesson-1', [home, fullSchool]),
      lessonOf('lesson-2', [office]),
      lessonOf('lesson-3', [goHome]),
      lessonOf('lesson-4', [park]),
    ])

    const wordIds = draftBriefsOf(content, { count: 10, pending: [] }).map(({ wordId }) => wordId)

    expect(wordIds).not.toContain('word-school')
  })

  it("writes a brief for the first lesson after the word's own that is no unit lesson", () => {
    const briefs = draftBriefsOf(fourLessons, { count: 10, pending: [] })

    expect(briefs.find(({ wordId }) => wordId === 'word-office')?.fromLessonId).toBe('lesson-4')
  })

  it('writes a brief for a lesson after every lesson its later frames name', () => {
    const homeWithLaterFrame: LexiconEntry = {
      ...home,
      frames: [
        ...home.frames,
        { frame: 'This is my home.', gappedFrame: 'This is my ____.', fromLessonId: 'lesson-4' },
      ],
    }
    const content = contentOf([
      lessonOf('lesson-1', [homeWithLaterFrame, school]),
      lessonOf('lesson-2', [office]),
      lessonOf('lesson-3', [goHome]),
      lessonOf('lesson-4', [park]),
      lessonOf('lesson-5', [yard]),
    ])

    const [brief] = draftBriefsOf(content, { count: 1, pending: [] })

    expect(brief?.fromLessonId).toBe('lesson-5')
  })

  it('prints no brief for a word no lesson after its frames can take', () => {
    const briefs = draftBriefsOf(fourLessons, { count: 10, pending: [] })

    expect(briefs.map(({ wordId }) => wordId)).not.toContain('word-park')
  })

  it('prints the first briefs in curriculum order, as many as the count asks', () => {
    const briefs = draftBriefsOf(fourLessons, { count: 3, pending: [] })

    expect(briefs.map(({ wordId }) => wordId)).toEqual(['word-home', 'word-school', 'word-office'])
  })

  it('prints no brief for a word a pending file of drafts holds a frame of', () => {
    const pendingDrafts = [
      { wordId: 'word-home', fromLessonId: 'lesson-2', frame: 'My home is big.' },
    ]

    const briefs = draftBriefsOf(fourLessons, { count: 10, pending: [pendingDrafts] })

    expect(briefs.map(({ wordId }) => wordId)).not.toContain('word-home')
  })

  it("prints no brief for a word a pending words.json holds a frame of that the content's words.json lacks", () => {
    const homeWithPendingFrame: LexiconEntry = {
      ...home,
      frames: [
        home.frames[0],
        { frame: 'My home is big.', gappedFrame: 'My ____ is big.', fromLessonId: 'lesson-2' },
      ],
    }
    const pendingWords = [homeWithPendingFrame, office]

    const briefs = draftBriefsOf(fourLessons, { count: 10, pending: [pendingWords] })

    expect(briefs.map(({ wordId }) => wordId)).toEqual([
      'word-school',
      'word-office',
      'word-go-home',
    ])
  })

  it("prints a brief for a word whose pending frame the content's words.json has since merged", () => {
    const mergedFrame = {
      frame: 'My home is big.',
      gappedFrame: 'My ____ is big.',
      fromLessonId: 'lesson-2',
    }
    const homeWithMergedFrame: LexiconEntry = {
      ...home,
      frames: [home.frames[0], mergedFrame],
    }
    const content = contentOf([
      lessonOf('lesson-1', [homeWithMergedFrame, school]),
      lessonOf('lesson-2', [office]),
      lessonOf('lesson-3', [goHome]),
      lessonOf('lesson-4', [park]),
    ])
    const pendingDrafts = [
      { wordId: 'word-home', fromLessonId: 'lesson-2', frame: mergedFrame.frame },
    ]

    const briefs = draftBriefsOf(content, {
      count: 10,
      pending: [pendingDrafts, [homeWithMergedFrame]],
    })

    expect(briefs.map(({ wordId }) => wordId)).toContain('word-home')
  })
})

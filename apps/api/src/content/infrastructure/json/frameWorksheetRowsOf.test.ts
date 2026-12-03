import { describe, expect, it } from 'vitest'
import { frameWorksheetOf } from './frameWorksheetOf'
import { frameWorksheetRowsOf } from './frameWorksheetRowsOf'
import type { LessonOfFiles, LexiconEntry } from './readLessonContentFiles'

const home: LexiconEntry = {
  id: 'lesson-1-1',
  lemma: 'home',
  partOfSpeech: 'noun',
  frames: [{ frame: 'This is my home.', gappedFrame: 'This is my ____.' }],
  gloss: { es: 'hogar' },
  definition: 'the place where you live',
}

const school: LexiconEntry = {
  id: 'lesson-1-2',
  lemma: 'school',
  partOfSpeech: 'noun',
  frames: [{ frame: 'We are at school.', gappedFrame: 'We are at ____.' }],
  gloss: {},
}

const office: LexiconEntry = {
  id: 'lesson-1-3',
  lemma: 'office',
  partOfSpeech: 'noun',
  frames: [{ frame: 'She is at the office.', gappedFrame: 'She is at the ____.' }],
  gloss: { es: 'oficina' },
}

const homeWithLaterFrame: LexiconEntry = {
  ...home,
  frames: [
    ...home.frames,
    {
      frame: 'When do you go home?',
      gappedFrame: 'When do you go ____?',
      fromLessonId: 'lesson-7',
    },
  ],
}

const lexicon = [homeWithLaterFrame, school, office]

const lessonOf = (words: ReadonlyArray<LexiconEntry>): LessonOfFiles => ({
  content: {
    id: 'lesson-1',
    theme: 'A day in town',
    durationSeconds: 300,
    requiredSchoolLevel: 1,
    wordIds: words.map(({ id }) => id),
  },
  words,
})

const content = { lexicon, lessons: [lessonOf(lexicon)] }

const markdownFramesOf = (worksheet: string): ReadonlyArray<string | undefined> =>
  worksheet
    .split('\n')
    .slice(2)
    .map((line) => line.split(' | ')[1])

describe('frameWorksheetRowsOf', () => {
  it("holds a new frame's word id, word, gloss, definition and anchor frame, its gap filled with each other word of the word's lesson", () => {
    const rows = frameWorksheetRowsOf(content, [home, school, office])

    expect(rows).toEqual([
      {
        wordId: 'lesson-1-1',
        word: 'home',
        frame: 'When do you go home?',
        glossEs: 'hogar',
        definition: 'the place where you live',
        anchorFrame: 'This is my home.',
        filledGaps: ['When do you go school?', 'When do you go office?'],
      },
    ])
  })

  it('holds null for a gloss and a definition the entry leaves out', () => {
    const [row] = frameWorksheetRowsOf(content, [homeWithLaterFrame, office])

    expect(row).toMatchObject({ wordId: 'lesson-1-2', glossEs: null, definition: null })
  })

  it("holds one object per frame absent from the base, in the Markdown table's order", () => {
    const base = [home]

    const frames = frameWorksheetRowsOf(content, base).map(({ frame }) => frame)

    expect(frames).toEqual(['When do you go home?', 'We are at school.', 'She is at the office.'])
    expect(markdownFramesOf(frameWorksheetOf(content, base))).toEqual(frames)
  })
})

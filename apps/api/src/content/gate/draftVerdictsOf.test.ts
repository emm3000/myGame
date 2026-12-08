import { MAXIMUM_FRAMES } from '@mygame/contracts'
import { describe, expect, it } from 'vitest'
import { frameWorksheetRowsOf } from '../infrastructure/json/frameWorksheetRowsOf'
import type { LexiconEntry } from '../infrastructure/json/readLessonContentFiles'
import {
  afterLessonOne,
  entryOf,
  laterFrameOf,
  lessonOneStructures,
} from './contentGate.testSupport'
import { draftVerdictsOf } from './draftVerdictsOf'

const leave = entryOf('word-1', 'leave', 'We leave home.', { partOfSpeech: 'verb' })

const newAtHome = entryOf('word-2', 'new', 'My home is new.', { partOfSpeech: 'adjective' })

const unitAtLessonFour = entryOf('unit-1', 'work on', 'We work on the food.', {
  partOfSpeech: 'verb',
  source: 'phave',
  gappedFrame: 'We ____ ____ the food.',
})

const homeWith = (...laterFrames: ReadonlyArray<ReturnType<typeof laterFrameOf>>): LexiconEntry =>
  entryOf('lesson-1-1', 'home', 'This is my home.', {
    definition: 'we have food at this',
    laterFrames,
  })

const contentWithHome = (home: LexiconEntry, ...lastLessons: ReadonlyArray<LexiconEntry>) => {
  const content = afterLessonOne(lessonOneStructures, leave, newAtHome, ...lastLessons)
  const lexicon = content.lexicon.map((entry) => (entry.id === home.id ? home : entry))
  return {
    ...content,
    lexicon,
    lessons: content.lessons.map((lesson) => ({
      ...lesson,
      words: lesson.words.map((word) => (word.id === home.id ? home : word)),
    })),
  }
}

const homeDraft = (frame: string, fromLessonId = 'lesson-2') => ({
  wordId: 'lesson-1-1',
  fromLessonId,
  frame,
})

describe('draftVerdictsOf', () => {
  it('gives a draft with no failure exactly the row frameWorksheetRowsOf gives its frame', () => {
    const given = contentWithHome(homeWith())
    const draft = homeDraft('Do you have food at home?')
    const written = contentWithHome(homeWith(laterFrameOf('home', draft.frame, 'lesson-2')))

    expect(draftVerdictsOf(given, [draft])).toEqual([
      { draft, row: frameWorksheetRowsOf(written, given.lexicon)[0] },
    ])
  })

  it('gives a draft that breaks the frame rule its failures and no row', () => {
    const draft = homeDraft('We leave home.')

    expect(draftVerdictsOf(contentWithHome(homeWith()), [draft])).toEqual([
      {
        draft,
        failures: [
          'lesson-1-1, later frame for lesson-2: frame holds leave, a word no earlier lesson teaches',
        ],
      },
    ])
  })

  it('gives a draft that pushes its word past the most frames a word holds that failure and no row', () => {
    const fullHome = homeWith(
      laterFrameOf('home', 'Do you have food at home?', 'lesson-2'),
      laterFrameOf('home', 'Do they work at home?', 'lesson-2'),
    )
    const draft = homeDraft('We have money at home.')

    expect(draftVerdictsOf(contentWithHome(fullHome), [draft])).toEqual([
      { draft, failures: [`lesson-1-1: A word holds at most ${MAXIMUM_FRAMES} frames`] },
    ])
  })

  it("appends a draft after its word's frames, so it is the frame named as repeating an earlier one", () => {
    const given = contentWithHome(
      homeWith(laterFrameOf('home', 'Do you have food at home?', 'lesson-3')),
    )
    const draft = homeDraft('We have food at home.')

    expect(draftVerdictsOf(given, [draft])).toEqual([
      {
        draft,
        failures: [
          'lesson-1-1, later frame for lesson-2: frame repeats food at ____, the words around the gap of lesson-1-1, later frame for lesson-3',
        ],
      },
    ])
  })

  it.each([
    [
      'a lesson the curriculum does not list',
      'lesson-9',
      ', a lesson the curriculum does not list',
    ],
    ['a unit lesson', 'lesson-4', ', a unit lesson'],
    ["a lesson not after its word's own", 'lesson-1', ', which is not after its own lesson-1'],
  ])('gives a draft that names %s that failure and no row', (_, fromLessonId, reason) => {
    const draft = homeDraft('Do you have food at home?', fromLessonId)

    expect(draftVerdictsOf(contentWithHome(homeWith(), unitAtLessonFour), [draft])).toEqual([
      { draft, failures: [`lesson-1-1: later frame names ${fromLessonId}${reason}`] },
    ])
  })

  it('gives a draft that fails check 6, grammar, that failure and no row', () => {
    const draft = homeDraft('They are working at home.')

    expect(draftVerdictsOf(contentWithHome(homeWith()), [draft])).toEqual([
      {
        draft,
        failures: [
          'lesson-1-1, later frame for lesson-2: frame holds working, an -ing inflection no structure admits',
        ],
      },
    ])
  })

  it.each([
    ['zero', 'Do you have food?', 0],
    ['two', 'Do you have food at home, at my home?', 2],
  ])(
    'gives a draft that holds its lemma %s times a failure, never a thrown error',
    (_, frame, times) => {
      const [verdict] = draftVerdictsOf(contentWithHome(homeWith()), [homeDraft(frame)])

      expect(verdict).toEqual({
        draft: homeDraft(frame),
        failures: expect.arrayContaining([
          `lesson-1-1, later frame for lesson-2: frame holds home ${times} times, not once`,
        ]),
      })
    },
  )

  it('checks each draft alone, so two drafts that each fit the room left in a word both get a row', () => {
    const given = contentWithHome(
      homeWith(laterFrameOf('home', 'Do you have food at home?', 'lesson-3')),
    )
    const drafts = [homeDraft('Do they work at home?'), homeDraft('We have money at home.')]

    expect(draftVerdictsOf(given, drafts).map((verdict) => 'row' in verdict)).toEqual([true, true])
  })

  it('leaves out every failure the content as given already reports', () => {
    const given = contentWithHome(homeWith())
    const brokenSchool = entryOf('lesson-1-2', 'school', 'We are at school.', {
      gappedFrame: 'We are at home.',
    })
    const withBrokenSchool = {
      ...given,
      lexicon: given.lexicon.map((entry) => (entry.id === brokenSchool.id ? brokenSchool : entry)),
      lessons: given.lessons.map((lesson) => ({
        ...lesson,
        words: lesson.words.map((word) => (word.id === brokenSchool.id ? brokenSchool : word)),
      })),
    }
    const draft = homeDraft('Do you have food at home?')

    expect(draftVerdictsOf(withBrokenSchool, [draft]).map((verdict) => 'row' in verdict)).toEqual([
      true,
    ])
  })

  it('gives a draft that names a word the lexicon does not hold a failure and no row', () => {
    const draft = { wordId: 'word-9', fromLessonId: 'lesson-2', frame: 'We are at home.' }

    expect(draftVerdictsOf(contentWithHome(homeWith()), [draft])).toEqual([
      { draft, failures: ['word-9: draft names a word the lexicon does not hold'] },
    ])
  })
})

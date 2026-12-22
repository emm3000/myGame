import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, cleanup, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { fakeBrowserVoice } from '@/voice/fakeBrowserVoice.testSupport'
import {
  learnerWith,
  openLesson,
  openNextLesson,
  readAgain,
  showNextWord,
  twoWordLesson,
  wayOnLinks,
  wordBlock,
  wordHeading,
} from './openLesson.testSupport'

const threeLessonsWithUnread = (...unread: ReadonlyArray<string>): LearnerOverview =>
  learnerWith([twoWordLesson(1), twoWordLesson(2), twoWordLesson(3)], {
    nextStep: reviewsDue(15, ...unread),
  })

const threeUnread = threeLessonsWithUnread('lesson-1', 'lesson-2', 'lesson-3')

it('offers the reviews from every word when no other lesson is unread', async () => {
  startFakeApi({ learner: threeLessonsWithUnread('lesson-1') })
  await openLesson(1)

  expect(wayOnLinks()).toEqual(['/reviews'])
  await showNextWord()
  expect(wayOnLinks()).toEqual(['/reviews'])
})

it('visits every unread lesson in order, and then offers the reviews', async () => {
  startFakeApi({ learner: threeUnread })
  await openLesson(1)

  expect(wayOnLinks()).toEqual(['/learn/lessons/lesson-2'])
  await openNextLesson()
  expect(wayOnLinks()).toEqual(['/learn/lessons/lesson-3'])
  await openNextLesson()

  expect(wayOnLinks()).toEqual(['/reviews'])
})

it.each([
  ['the third', threeUnread],
  ['one that is not unread', threeLessonsWithUnread('lesson-1', 'lesson-2')],
])('visits each unread lesson once when entered at %s', async (_case, learner) => {
  startFakeApi({ learner })
  await openLesson(3)

  expect(wayOnLinks()).toEqual(['/learn/lessons/lesson-1'])
  await openNextLesson()
  expect(wayOnLinks()).toEqual(['/learn/lessons/lesson-2'])
  await openNextLesson()

  expect(wayOnLinks()).toEqual(['/reviews'])
})

it('offers a lesson again to a player who left the lessons and came back', async () => {
  startFakeApi({ learner: threeUnread })
  await openLesson(1)
  await openNextLesson()
  cleanup()

  await openLesson(3)

  expect(wayOnLinks()).toEqual(['/learn/lessons/lesson-1'])
})

it('opens each lesson at its first word', async () => {
  startFakeApi({ learner: threeUnread })
  await openLesson(1)
  await showNextWord()

  await openNextLesson()

  expect(wordHeading('first2')).toBeDefined()
})

it('opens each lesson in a hue the last word did not have', async () => {
  startFakeApi({ learner: threeUnread })
  await openLesson(3)
  expect(wordBlock('first3').getAttribute('data-hue')).toBe('peach')
  await showNextWord()
  expect(wordBlock('second3').getAttribute('data-hue')).toBe('mint')

  await openNextLesson()
  expect(wordBlock('first1').getAttribute('data-hue')).toBe('periwinkle')
  await openNextLesson()

  expect(wordBlock('first2').getAttribute('data-hue')).toBe('lavender')
})

it('keeps the hue of the word when the lesson is read again', async () => {
  startFakeApi({ learner: threeUnread })
  await openLesson(1)
  await showNextWord()

  await readAgain()

  expect(wordBlock('second1').getAttribute('data-hue')).toBe('mint')
})

it('stops the voice when the player goes on', async () => {
  startFakeApi({ learner: threeUnread })
  const voice = fakeBrowserVoice({ canSpeak: true })
  await openLesson(1, voice)
  act(() => screen.getByRole('button', { name: es.lessonsLessonWordListen() }).click())
  expect(voice.isSpeaking()).toBe(true)

  await openNextLesson()

  expect(voice.isSpeaking()).toBe(false)
})

it('stands under the word, outside its block', async () => {
  startFakeApi({ learner: threeLessonsWithUnread() })

  await openLesson(1)

  const reviews = screen.getByRole('link', { name: es.reviewStart() })
  expect(wordBlock('first1').contains(reviews)).toBe(false)
  expect(
    wordBlock('first1').compareDocumentPosition(reviews) & Node.DOCUMENT_POSITION_FOLLOWING,
  ).not.toBe(0)
})

it('names the reviews in English under none', async () => {
  const learner = { ...threeUnread, scaffold: 'none', chromePhase: 'english' } as const
  startFakeApi({ learner: { ...learner, nextStep: reviewsDue(5) } })

  await openLesson(1)

  expect(screen.getByRole('link', { name: en.reviewStart() })).toBeDefined()
})

import type { LearnerOverview } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'

const learnerHolding = (count: number, total: number): LearnerOverview => ({
  ...knownLearner,
  learning: { retainedWords: { count, total } },
})

const ring = (): HTMLElement => within(screen.getByRole('banner')).getByRole('img')

it('is hidden while the count is null', async () => {
  startFakeApi()

  await openSignedIn('/')

  expect(within(screen.getByRole('banner')).queryByRole('img')).toBeNull()
})

it.each(['/', '/learn'])('says the retained words to a screen reader at %s', async (address) => {
  startFakeApi({ learner: learnerHolding(3, 5) })

  await openSignedIn(address)

  expect(ring().getAttribute('aria-label')).toBe('3 de 5 palabras aprendidas')
})

it('says a total of one word in the singular', async () => {
  startFakeApi({ learner: learnerHolding(1, 1) })

  await openSignedIn('/')

  expect(ring().getAttribute('aria-label')).toBe('1 de 1 palabra aprendida')
})

it.each<[string, CopyLanguage, string]>([
  [
    'Spanish alone in the Spanish phase',
    { scaffold: 'es', chromePhase: 'scaffold' },
    '3 de 5 palabras aprendidas',
  ],
  [
    'English and in Spanish in the both phase',
    { scaffold: 'es', chromePhase: 'both' },
    '3 of 5 words learned 3 de 5 palabras aprendidas',
  ],
  [
    'English alone in the English phase',
    { scaffold: 'es', chromePhase: 'english' },
    '3 of 5 words learned',
  ],
  ['English under none', { scaffold: 'none', chromePhase: 'english' }, '3 of 5 words learned'],
])('names the retained words in %s', async (_phase, language, name) => {
  startFakeApi({ learner: { ...learnerHolding(3, 5), ...language } })

  await openSignedIn('/')

  expect(ring().getAttribute('aria-label')).toBe(name)
})

it.each<[string, CopyLanguage]>([
  ['es', { scaffold: 'es', chromePhase: 'scaffold' }],
  ['en', { scaffold: 'none', chromePhase: 'english' }],
])('marks its name as %s', async (language, copyLanguage) => {
  startFakeApi({ learner: { ...learnerHolding(3, 5), ...copyLanguage } })

  await openSignedIn('/')

  expect(ring().getAttribute('lang')).toBe(language)
})

const risingSegments = (): ReadonlyArray<Element> => [
  ...ring().querySelectorAll('[data-registers="ring"]'),
]

const spokenLine = (): Element | null => document.querySelector('[aria-live="polite"] > span')

const readAgain = (): Promise<void> => act(async () => fakeRouter.refresh())

const retainOneMoreWord = async (): Promise<void> => {
  const api = startFakeApi({ learner: learnerHolding(1, 5) })
  await openSignedIn('/')
  api.learner = { ...learnerHolding(2, 5), readAt: '2026-11-10T09:01:00.000Z' }
  await readAgain()
}

it('moves no segment at the first read', async () => {
  startFakeApi({ learner: learnerHolding(1, 5) })

  await openSignedIn('/')

  expect(risingSegments()).toHaveLength(0)
})

it('moves one segment when a word is retained', async () => {
  await retainOneMoreWord()

  expect(ring().getAttribute('aria-label')).toBe('2 de 5 palabras aprendidas')
  expect(risingSegments()).toHaveLength(1)
})

it('moves at once under reduced motion', async () => {
  await retainOneMoreWord()

  const motionClasses = risingSegments()
    .flatMap((segment) => [...segment.classList])
    .filter((name) => name.includes('transition-'))
  expect(motionClasses).toEqual(['motion-safe:transition-ring'])
})

it('speaks a retained word once, through the draws that follow', async () => {
  await retainOneMoreWord()
  const lineAtTheRise = spokenLine()

  await readAgain()

  expect(lineAtTheRise?.textContent).toBe('2 de 5 palabras aprendidas')
  expect(spokenLine()).toBe(lineAtTheRise)
})

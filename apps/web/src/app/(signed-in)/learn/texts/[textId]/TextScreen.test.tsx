import { en, es } from '@mygame/catalog'
import type { OpenText } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import TextPage from './page'

const courseText: OpenText = {
  id: 'text-1',
  title: 'A New Course',
  sentences: [
    [
      { text: 'I live in a little old ', support: null },
      { text: 'house', support: { shown: 'beside', text: 'casa', language: 'es' } },
      { text: ' by the river.', support: null },
    ],
    [
      { text: 'This fall I started a ', support: null },
      { text: 'course', support: { shown: 'onTap', text: 'curso', language: 'es' } },
      { text: '.', support: null },
    ],
    [
      { text: 'We read the ', support: null },
      { text: 'news', support: { shown: 'onTap', text: 'new information', language: 'en' } },
      { text: ' together.', support: null },
    ],
  ],
}

const openText = (textId = courseText.id): Promise<void> =>
  openSignedIn(`/learn/texts/${textId}`, () =>
    TextPage({ params: Promise.resolve({ textId }), searchParams: Promise.resolve({}) }),
  )

const buttonOf = (name: string): HTMLElement => screen.getByRole('button', { name })

const firstSay = (): HTMLElement =>
  screen.getAllByRole('button', { name: es.todaySentenceSay() })[0] as HTMLElement

const tap = (button: HTMLElement): Promise<void> => act(async () => void fireEvent.click(button))

const helpUnder = (word: HTMLElement): HTMLElement | null =>
  document.getElementById(word.getAttribute('aria-controls') ?? '')

it('shows the text of the address under its title, in English', async () => {
  startFakeApi({ text: courseText })

  await openText()

  expect(screen.getByRole('heading', { level: 1, name: 'A New Course' }).lang).toBe('en')
  expect(screen.getByText(/by the river\./).lang).toBe('en')
  expect(screen.getByRole('region', { name: 'A New Course' })).toBeDefined()
})

it('leads back to Learn, in English under none', async () => {
  startFakeApi({
    text: courseText,
    learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' },
  })

  await openText()

  const link = screen.getByRole('link', { name: en.lessonsGoToLessons() })
  expect(link.getAttribute('href')).toBe('/learn')
})

it('shows the help of a new word beside it', async () => {
  startFakeApi({ text: courseText })

  await openText()

  expect(screen.getByText('casa').lang).toBe('es')
  expect(screen.queryByRole('button', { name: 'house' })).toBeNull()
})

it.each([
  ['its Spanish gloss', 'course', 'curso', 'es'],
  ['its English definition', 'news', 'new information', 'en'],
])('shows %s at a tap on a known word', async (_help, word, help, language) => {
  startFakeApi({ text: courseText })
  await openText()
  const regionBeforeTap = helpUnder(buttonOf(word))
  const textBeforeTap = regionBeforeTap?.textContent

  await tap(buttonOf(word))

  expect([textBeforeTap, regionBeforeTap?.textContent]).toEqual(['', help])
  expect(screen.getByText(help).lang).toBe(language)
  expect(buttonOf(word).getAttribute('aria-expanded')).toBe('true')
})

it('has the place of a help announced before the tap that fills it', async () => {
  startFakeApi({ text: courseText })

  await openText()

  const region = helpUnder(buttonOf('course'))
  expect(region?.getAttribute('role')).toBe('status')
  expect(region?.getAttribute('aria-live')).toBe('polite')
})

it('closes the help at a second tap on its word', async () => {
  startFakeApi({ text: courseText })
  await openText()

  await tap(buttonOf('course'))
  await tap(buttonOf('course'))

  expect(screen.queryByText('curso')).toBeNull()
  expect(buttonOf('course').getAttribute('aria-expanded')).toBe('false')
})

it('asks the api for nothing at a tap on a word', async () => {
  const api = startFakeApi({ text: courseText })
  await openText()
  const askedToOpen = api.asked.length

  await tap(buttonOf('course'))

  expect(api.asked.slice(askedToOpen)).toEqual([])
})

it('keeps the open sentence and the help of a word when it is read again', async () => {
  const api = startFakeApi({ text: courseText })
  await openText()
  await tap(buttonOf('course'))
  await tap(firstSay())
  api.text = { ...courseText, title: 'The Same Course' }

  await act(async () => fakeRouter.refresh())

  expect(screen.getByRole('heading', { level: 1, name: 'The Same Course' })).toBeDefined()
  expect(screen.getByText('curso')).toBeDefined()
  expect(buttonOf(es.lessonsLessonWordListen())).toBeDefined()
})

it('says there is nothing to read for a text not reached yet', async () => {
  startFakeApi({ text: courseText })

  await openText('text-9')

  expect(screen.getByText(es.lessonsLessonNothingToRead())).toBeDefined()
})

it('shows a text that had nothing to read once a new read finds it', async () => {
  const api = startFakeApi({ textStatus: 404 })
  await openText()
  api.text = courseText
  api.textStatus = 200

  await act(async () => fakeRouter.refresh())

  expect(screen.getByRole('heading', { level: 1, name: 'A New Course' })).toBeDefined()
  expect(screen.queryByText(es.lessonsLessonNothingToRead())).toBeNull()
})

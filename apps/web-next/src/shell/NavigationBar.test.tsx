import { en } from '@mygame/catalog'
import { act, fireEvent, screen, waitFor, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, reviewsDue, startFakeApi } from '@/testing/startFakeApi.testSupport'

const tabs = (): ReadonlyArray<HTMLElement> =>
  within(screen.getByRole('navigation', { name: 'Townword' })).getAllByRole('link')

const openTabs = (): ReadonlyArray<string | null> =>
  tabs()
    .filter((tab) => tab.getAttribute('aria-current') === 'page')
    .map((tab) => tab.textContent)

it('has Today, Learn and Me', async () => {
  startFakeApi()

  await openSignedIn('/')

  expect(tabs().map((tab) => [tab.textContent, tab.getAttribute('href')])).toEqual([
    ['Hoy', '/'],
    ['Aprender', '/learn'],
    ['Yo', '/me'],
  ])
})

it.each([
  ['/', 'Hoy'],
  ['/learn', 'Aprender'],
  ['/learn/texts/text-1', 'Aprender'],
  ['/me', 'Yo'],
])('reads the open tab of %s from the address', async (address, openTab) => {
  startFakeApi()

  await openSignedIn(address)

  expect(openTabs()).toEqual([openTab])
})

it.each([
  ['Aprender', '/learn'],
  ['Yo', '/me'],
])('goes back to Today from %s, opened by its tab', async (tab, address) => {
  startFakeApi()
  await openSignedIn('/')

  await act(async () => void fireEvent.click(screen.getByRole('link', { name: tab })))
  const openedAddress = window.location.pathname
  await act(async () => window.history.back())

  expect(openedAddress).toBe(address)
  await waitFor(() => expect(openTabs()).toEqual(['Hoy']))
})

it.each(['/learn/lessons/lesson-1', '/reviews', '/placement'])(
  'is not drawn on the task screen %s',
  async (address) => {
    startFakeApi()

    await openSignedIn(address)

    expect(screen.getByRole('main')).toBeDefined()
    expect(screen.queryByRole('navigation')).toBeNull()
  },
)

it('draws the focus ring of a tab outside its edge', async () => {
  startFakeApi()

  await openSignedIn('/')

  const rings = tabs().map((tab) =>
    [...tab.querySelectorAll('span')]
      .flatMap((part) => [...part.classList])
      .filter((name) => name.includes('outline-offset')),
  )
  expect(rings).toEqual(Array(3).fill(['group-focus-visible:outline-offset-2']))
})

it('counts the reviews due on Learn', async () => {
  startFakeApi({ learner: { ...knownLearner, nextStep: reviewsDue(5) } })

  await openSignedIn('/')

  expect(screen.getByRole('link', { name: 'Aprender Repasos pendientes: 5' })).toBeDefined()
})

it('draws no count on Learn with no review due', async () => {
  startFakeApi()

  await openSignedIn('/')

  expect(tabs().map((tab) => tab.textContent)).toContain('Aprender')
})

it('names each tab in English over Spanish in the both phase', async () => {
  startFakeApi({ learner: { ...knownLearner, chromePhase: 'both' } })

  await openSignedIn('/')

  expect(screen.getByRole('link', { name: 'Today Hoy' })).toBeDefined()
})

it('names the tabs and the count in English under none', async () => {
  startFakeApi({
    learner: {
      ...knownLearner,
      scaffold: 'none',
      chromePhase: 'english',
      nextStep: reviewsDue(1),
    },
  })

  await openSignedIn('/')

  expect(screen.getByRole('link', { name: `Learn ${en.reviewDue({ count: '1' })}` })).toBeDefined()
})

import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownLearner, knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

const signedIn = (overrides: Partial<ApiClient> = {}): ApiClient =>
  stubApiClient({ currentPlayer: async () => knownPlayer, ...overrides })

const servingLearner = (learner: Partial<LearnerOverview>): ApiClient =>
  signedIn({ learner: async () => ({ ok: true, value: { ...knownLearner, ...learner } }) })

const withFailedRead = signedIn({
  learner: async () => ({ ok: false, refusal: 'Unexpected', error: undefined }),
})

const reviewsDue = (count: number): Partial<LearnerOverview> => ({
  nextStep: {
    kind: 'reviews',
    count,
    formats: { recognition: count, recall: 0, sentence: 0 },
    readFirst: [],
    lessonId: null,
  },
})

const tabs = async (): Promise<ReadonlyArray<HTMLElement>> =>
  within(await screen.findByRole('navigation', { name: 'Townword' })).getAllByRole('link')

const openTabs = async (): Promise<ReadonlyArray<string | null>> =>
  (await tabs())
    .filter((tab) => tab.getAttribute('aria-current') === 'page')
    .map((tab) => tab.textContent)

it('the bar has Today, Learn and Me', async () => {
  renderAppAt('/', signedIn())

  const drawn = (await tabs()).map((tab) => [tab.textContent, tab.getAttribute('href')])

  expect(drawn).toEqual([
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
])('reads the open tab of %s from the path', async (path, tab) => {
  renderAppAt(path, signedIn())

  expect(await openTabs()).toEqual([tab])
})

it("adds an entry to the browser's history at a tab", async () => {
  const router = renderAppAt('/', signedIn())
  const [, learn] = await tabs()
  if (learn === undefined) {
    throw new Error('no Learn tab')
  }

  fireEvent.click(learn)
  await vi.waitFor(() => expect(router.state.location.pathname).toBe('/learn'))
  act(() => router.history.back())

  await vi.waitFor(() => expect(router.state.location.pathname).toBe('/'))
})

it.each(['/learn/lessons/lesson-1', '/reviews', '/placement'])(
  'draws no bar on the task screen %s',
  async (path) => {
    renderAppAt(path, signedIn())
    await screen.findByRole('main')

    expect(screen.queryByRole('navigation', { name: 'Townword' })).toBeNull()
  },
)

it('draws the focus ring of a tab outside its edge', async () => {
  renderAppAt('/', signedIn())

  const rings = (await tabs()).map((tab) =>
    [...tab.querySelectorAll('span')]
      .flatMap((part) => [...part.classList])
      .filter((name) => name.includes('outline-offset')),
  )

  expect(rings).toEqual(Array(3).fill(['group-focus-visible:outline-offset-2']))
})

it.each(['/', '/learn'])('keeps the bar over a failed learner read at %s', async (path) => {
  renderAppAt(path, withFailedRead)
  await screen.findByRole('button', { name: es.lessonsTryAgain() })

  expect(await tabs()).toHaveLength(3)
})

it.each(['/', '/learn'])('draws no sign-out on a failed learner read at %s', async (path) => {
  renderAppAt(path, withFailedRead)
  await screen.findByRole('button', { name: es.lessonsTryAgain() })

  expect(screen.queryByRole('button', { name: es.shellSignOut() })).toBeNull()
})

it('counts the reviews due on Learn', async () => {
  renderAppAt('/', servingLearner(reviewsDue(5)))

  expect(await screen.findByRole('link', { name: 'Aprender Repasos pendientes: 5' })).toBeDefined()
})

it('draws no count on Learn with no review due', async () => {
  renderAppAt('/', servingLearner({}))
  await screen.findByText(es.reviewNoneDue())

  expect((await tabs()).map((tab) => tab.textContent)).toContain('Aprender')
})

it('names each tab in English over Spanish in the both phase', async () => {
  renderAppAt('/me', servingLearner({ scaffold: 'es', chromePhase: 'both' }))

  expect(await screen.findByRole('link', { name: 'Today Hoy' })).toBeDefined()
})

it('names the tabs in English under none', async () => {
  renderAppAt('/me', servingLearner({ scaffold: 'none', chromePhase: 'english', ...reviewsDue(1) }))

  expect(
    await screen.findByRole('link', { name: `Learn ${en.reviewDue({ count: '1' })}` }),
  ).toBeDefined()
})

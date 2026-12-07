import { es } from '@mygame/catalog'
import type { TownOverview } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
import { assert, expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'

const signedInClient = stubApiClient({ currentPlayer: async () => knownPlayer })

const servingTown = (town: TownOverview): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    town: async () => ({ ok: true, value: town }),
  })

const townHeading = (): Promise<HTMLElement> =>
  screen.findByRole('heading', { level: 1, name: new RegExp(knownTown.name) })

const shellHeader = async (): Promise<HTMLElement> => {
  const [header] = await screen.findAllByRole('banner')
  assert(header !== undefined)
  return header
}

const backLink = async (): Promise<HTMLElement> => within(await shellHeader()).findByRole('link')

it("holds the name and the label of the town in Town's header", async () => {
  renderAppAt('/town', signedInClient)

  const heading = await townHeading()

  expect((await shellHeader()).contains(heading)).toBe(true)
  expect(heading.textContent).toBe(`${knownTown.name} · ${es.townLabelTown()}`)
})

it('names a city as a city in the header', async () => {
  renderAppAt('/town', servingTown({ ...knownTown, label: 'city' }))

  expect((await townHeading()).textContent).toBe(`${knownTown.name} · ${es.townLabelCity()}`)
})

it('writes the name of the town once on Town', async () => {
  renderAppAt('/town', signedInClient)
  await townHeading()

  expect(within(screen.getByRole('main')).queryByText(knownTown.name)).toBeNull()
})

it('gives the back link and a link that sends control height', async () => {
  const router = renderAppAt('/report', signedInClient)
  const back = await backLink()
  await act(() => router.navigate({ to: '/me' }))
  const signOut = await screen.findByRole('button', { name: es.shellSignOut() })

  const heights = [back, signOut].map((control) =>
    control.className.split(' ').includes('min-h-control'),
  )
  expect(heights).toEqual([true, true])
})

it('keeps room on the page for the sticky foot under a focused control', async () => {
  renderAppAt('/town', signedInClient)
  await townHeading()

  expect(document.querySelector('html')?.className).toContain('scroll-pb-foot')
})

it("keeps Townword off the signed-in header and in the browser's title", async () => {
  const router = renderAppAt('/town', signedInClient)
  await townHeading()
  expect(within(await shellHeader()).queryByText(es.shellTitle())).toBeNull()

  await act(() => router.navigate({ to: '/report' }))

  expect(within(await shellHeader()).queryByText(es.shellTitle())).toBeNull()
  expect(document.title).toBe(es.shellTitle())
})

it.each([
  ['/report', es.shellNavigationToday(), '/'],
  ['/town/news', es.shellNavigationTown(), '/town'],
  ['/town/map', es.shellNavigationTown(), '/town'],
  ['/learn/texts/text-1', es.shellNavigationLearn(), '/learn'],
  ['/reviews', es.shellNavigationToday(), '/'],
  ['/placement', es.shellNavigationToday(), '/'],
  ['/learn/lessons/lesson-1', es.shellNavigationToday(), '/'],
  ['/learn/check/1/8', es.shellNavigationToday(), '/'],
])('links back from %s to %s, its open tab or Today on a task', async (path, tab, root) => {
  renderAppAt(path, signedInClient)

  const back = await backLink()

  expect([back.textContent, back.getAttribute('href')]).toEqual([tab, root])
})

const tabRoots = ['/', '/town', '/learn', '/me']

it.each(tabRoots)('draws no back link on the tab root %s', async (path) => {
  renderAppAt(path, signedInClient)

  const headerDoors = within(await shellHeader())
    .queryAllByRole('link')
    .map((link) => link.getAttribute('href') ?? '')
  expect(headerDoors.filter((href) => tabRoots.includes(href))).toEqual([])
})

it('titles Today in its header', async () => {
  renderAppAt('/', signedInClient)

  expect(
    within(await shellHeader()).getByRole('heading', { level: 1, name: es.shellNavigationToday() }),
  ).toBeDefined()
})

import { es } from '@mygame/catalog'
import { act, screen, within } from '@testing-library/react'
import { assert, expect, it } from 'vitest'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

const signedInClient = stubApiClient({ currentPlayer: async () => knownPlayer })

const learnHeading = (): Promise<HTMLElement> =>
  screen.findByRole('heading', { level: 1, name: es.shellNavigationLearn() })

const shellHeader = async (): Promise<HTMLElement> => {
  const [header] = await screen.findAllByRole('banner')
  assert(header !== undefined)
  return header
}

const backLink = async (): Promise<HTMLElement> => within(await shellHeader()).findByRole('link')

it('gives the back link and a link that sends control height', async () => {
  const router = renderAppAt('/learn/texts/text-1', signedInClient)
  const back = await backLink()
  await act(() => router.navigate({ to: '/me' }))
  const signOut = await screen.findByRole('button', { name: es.shellSignOut() })

  const heights = [back, signOut].map((control) =>
    control.className.split(' ').includes('min-h-control'),
  )
  expect(heights).toEqual([true, true])
})

it('keeps room on the page for the sticky foot under a focused control', async () => {
  renderAppAt('/learn', signedInClient)
  await learnHeading()

  expect(document.querySelector('html')?.className).toContain('scroll-pb-foot')
})

it("keeps Townword off the signed-in header and in the browser's title", async () => {
  const router = renderAppAt('/learn', signedInClient)
  await learnHeading()
  expect(within(await shellHeader()).queryByText(es.shellTitle())).toBeNull()

  await act(() => router.navigate({ to: '/learn/texts/$textId', params: { textId: 'text-1' } }))

  expect(within(await shellHeader()).queryByText(es.shellTitle())).toBeNull()
  expect(document.title).toBe(es.shellTitle())
})

it.each([
  ['/learn/texts/text-1', es.shellNavigationLearn(), '/learn'],
  ['/reviews', es.shellNavigationToday(), '/'],
  ['/placement', es.shellNavigationToday(), '/'],
  ['/learn/lessons/lesson-1', es.shellNavigationToday(), '/'],
])('links back from %s to %s, its open tab or Today on a task', async (path, tab, root) => {
  renderAppAt(path, signedInClient)

  const back = await backLink()

  expect([back.textContent, back.getAttribute('href')]).toEqual([tab, root])
})

const tabRoots = ['/', '/learn', '/me']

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
    await within(await shellHeader()).findByRole('heading', {
      level: 1,
      name: es.shellNavigationToday(),
    }),
  ).toBeDefined()
})

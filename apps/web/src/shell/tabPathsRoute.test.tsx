import { es } from '@mygame/catalog'
import { fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'

const signedInClient = stubApiClient({ currentPlayer: async () => knownPlayer })

it.each([
  'school',
  'school/lesson-1',
  'school/texts/text-1',
  'school/check/1/8',
  'settings',
  'news',
  'map',
  'map/3',
])('answers the old path %s with the not-found screen, never a redirect', async (oldPath) => {
  const router = renderAppAt(`/${oldPath}`, signedInClient)

  expect(await screen.findByText('Not Found')).toBeDefined()
  expect(router.state.location.pathname).toBe(`/${oldPath}`)
})

it.each([
  { from: '/', link: es.shellNavigationReport(), to: '/report' },
  { from: '/town/school', link: es.townGoToSchool(), to: '/learn' },
  { from: '/town/office', link: es.mapRowLink(), to: '/town/map' },
  { from: '/report', link: es.settingsTitle(), to: '/me' },
  { from: '/report', link: es.reportNewsAll(), to: '/town/news' },
  { from: '/learn/check/1/8', link: es.townGoToSchool(), to: '/learn' },
  { from: '/learn/texts/text-1', link: es.townGoToSchool(), to: '/learn' },
  { from: '/town/map/zero', link: es.mapBackToOwnArea(), to: '/town/map' },
])('opens $to from the link "$link" on $from', async ({ from, link, to }) => {
  const router = renderAppAt(from, signedInClient)

  fireEvent.click(await within(await screen.findByRole('main')).findByRole('link', { name: link }))

  await vi.waitFor(() => expect(router.state.location.pathname).toBe(to))
})

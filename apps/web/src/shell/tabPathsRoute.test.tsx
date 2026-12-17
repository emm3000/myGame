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
  'report',
  'town',
  'town/news',
  'town/school',
])('answers the old path %s with the not-found screen, never a redirect', async (oldPath) => {
  const router = renderAppAt(`/${oldPath}`, signedInClient)

  expect(await screen.findByText('Not Found')).toBeDefined()
  expect(router.state.location.pathname).toBe(`/${oldPath}`)
})

it('opens the lessons from a text with nothing to read', async () => {
  const router = renderAppAt('/learn/texts/text-1', signedInClient)

  fireEvent.click(
    await within(await screen.findByRole('main')).findByRole('link', {
      name: es.lessonsGoToLessons(),
    }),
  )

  await vi.waitFor(() => expect(router.state.location.pathname).toBe('/learn'))
})

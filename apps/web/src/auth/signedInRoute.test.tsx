import { es } from '@mygame/catalog'
import { fireEvent, screen, waitFor } from '@testing-library/react'
import { beforeEach, expect, it, vi } from 'vitest'
import { fakeRecorderPorts, takeSaying } from '../voice/fakeRecorderPorts.testSupport'
import { renderAppAt } from './renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from './stubApiClient.testSupport'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

it('sends a signed-out visitor to the sign-in screen', async () => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => undefined }))

  expect(await screen.findByRole('heading', { level: 1, name: es.authSignInTitle() })).toBeDefined()
})

it('returns a player who signs out to the sign-in screen', async () => {
  let isSignedIn = true
  renderAppAt(
    '/me',
    stubApiClient({
      currentPlayer: async () => (isSignedIn ? knownPlayer : undefined),
      signOut: async () => {
        isSignedIn = false
        return { ok: true, value: undefined }
      },
    }),
  )

  fireEvent.click(await screen.findByRole('button', { name: es.shellSignOut() }))

  expect(await screen.findByRole('heading', { level: 1, name: es.authSignInTitle() })).toBeDefined()
})

it('deletes every take at the tap on sign-out, before the api answers', async () => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [
      ['This is my home.', takeSaying('home')],
      ['I like this town.', takeSaying('town')],
    ],
  })
  const unansweredSignOut = new Promise<never>(() => undefined)
  renderAppAt(
    '/me',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      signOut: () => unansweredSignOut,
    }),
    { recorderPorts },
  )

  fireEvent.click(await screen.findByRole('button', { name: es.shellSignOut() }))

  await waitFor(() => expect(recorderPorts.keptTakes.size).toBe(0))
})

it('keeps the takes at a load that finds a session', async () => {
  const recorderPorts = fakeRecorderPorts({
    keptTakes: [['This is my home.', takeSaying('home')]],
  })
  renderAppAt('/me', stubApiClient({ currentPlayer: async () => knownPlayer }), { recorderPorts })

  await screen.findByRole('button', { name: es.shellSignOut() })

  expect(recorderPorts.keptTakes.size).toBe(1)
})

import { es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { beforeEach, expect, it, vi } from 'vitest'
import { fakeRecorderPorts } from '../voice/fakeRecorderPorts.testSupport'
import { renderAppAt } from './renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from './stubApiClient.testSupport'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

it('keeps a signed-in visitor away from the sign-in screen', async () => {
  renderAppAt('/sign-in', stubApiClient({ currentPlayer: async () => knownPlayer }))

  expect(
    await screen.findByRole('heading', { level: 1, name: es.shellNavigationToday() }),
  ).toBeDefined()
  expect(screen.queryByRole('heading', { name: es.authSignInTitle() })).toBeNull()
})

it.each(['/', '/sign-in'])(
  'deletes the takes before the sign-in form draws when a load of %s finds no session',
  async (path) => {
    let finishDeletion = (): void => undefined
    const deletion = new Promise<void>((resolve) => {
      finishDeletion = resolve
    })
    const deleteAll = vi.fn(() => deletion)
    const ports = fakeRecorderPorts()
    const recorderPorts = { ...ports, takes: { ...ports.takes, deleteAll } }
    renderAppAt(path, stubApiClient({ currentPlayer: async () => undefined }), { recorderPorts })
    await vi.waitFor(() => expect(deleteAll).toHaveBeenCalled())
    await act(async () => undefined)
    const formWhileDeleting = screen.queryByRole('heading', { name: es.authSignInTitle() })

    await act(async () => finishDeletion())

    expect(formWhileDeleting).toBeNull()
    expect(await screen.findByRole('heading', { name: es.authSignInTitle() })).toBeDefined()
  },
)

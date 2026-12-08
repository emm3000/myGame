import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { beforeEach, expect, it, vi } from 'vitest'
import { fakeRecorderPorts, takeSaying } from '../voice/fakeRecorderPorts.testSupport'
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

const fillCredentials = (): void => {
  fireEvent.change(screen.getByLabelText(es.authEmail()), { target: { value: 'next@example.com' } })
  fireEvent.change(screen.getByLabelText(es.authPassword()), { target: { value: 'password-1' } })
}

it.each([
  ['sign-in', '/sign-in', es.authSignInSubmit()],
  ['sign-up', '/sign-up', es.authSignUpSubmit()],
])(
  'deletes a take another tab stored after the %s form drew, before the next player is let in',
  async (_, path, submit) => {
    let isSignedIn = false
    let finishDeletion = (): void => undefined
    const deletion = new Promise<void>((resolve) => {
      finishDeletion = resolve
    })
    const ports = fakeRecorderPorts()
    const deleteAll = async (): Promise<void> => {
      await (isSignedIn ? deletion : undefined)
      await ports.takes.deleteAll()
    }
    const letIn = async (): Promise<{ readonly ok: true; readonly value: typeof knownPlayer }> => {
      isSignedIn = true
      return { ok: true, value: knownPlayer }
    }
    renderAppAt(
      path,
      stubApiClient({
        currentPlayer: async () => (isSignedIn ? knownPlayer : undefined),
        signIn: letIn,
        signUp: letIn,
      }),
      { recorderPorts: { ...ports, takes: { ...ports.takes, deleteAll } } },
    )
    const submitButton = await screen.findByRole('button', { name: submit })
    const slot = await ports.takes.openSlot('This is my home.')
    await slot.keep(takeSaying('the earlier player'))
    fillCredentials()

    await act(async () => void fireEvent.click(submitButton))
    const formWhileDeleting = screen.queryByRole('button', { name: submit })
    await act(async () => finishDeletion())
    await screen.findByRole('heading', { level: 1, name: es.shellNavigationToday() })

    expect([...ports.keptTakes.keys()]).toEqual([])
    expect(formWhileDeleting).not.toBeNull()
  },
)

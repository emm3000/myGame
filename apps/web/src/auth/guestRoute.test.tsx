import { es } from '@mygame/catalog'
import type { Player } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { beforeEach, expect, it, vi } from 'vitest'
import type { ApiOutcome, ApiRefusal } from '../api/apiClient'
import {
  type FakeRecorderPorts,
  fakeRecorderPorts,
  takeSaying,
} from '../voice/fakeRecorderPorts.testSupport'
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

const earlierPlayersTake = (): FakeRecorderPorts =>
  fakeRecorderPorts({ keptTakes: [['This is my home.', takeSaying('the earlier player')]] })

const failedSessionRead = async (): Promise<'unreachable'> => 'unreachable'

it.each([
  ['the failed read', '/', es.shellTitle()],
  ['the sign-in form', '/sign-in', es.authSignInTitle()],
])('draws %s when a load of %s fails to read the session', async (_, path, title) => {
  renderAppAt(path, stubApiClient({ currentPlayer: failedSessionRead }))

  expect(await screen.findByRole('heading', { level: 1, name: title })).toBeDefined()
})

it.each([
  ['/', es.shellTitle()],
  ['/sign-in', es.authSignInTitle()],
])('keeps the takes when a load of %s fails to read the session', async (path, title) => {
  const recorderPorts = earlierPlayersTake()
  renderAppAt(path, stubApiClient({ currentPlayer: failedSessionRead }), { recorderPorts })

  await screen.findByRole('heading', { level: 1, name: title })

  expect([...recorderPorts.keptTakes.keys()]).toEqual(['This is my home.'])
})

const formsThatOpenASession: ReadonlyArray<[string, string, string]> = [
  ['sign-in', '/sign-in', es.authSignInSubmit()],
  ['sign-up', '/sign-up', es.authSignUpSubmit()],
]

it.each(formsThatOpenASession)(
  'deletes the takes a failed session read kept at a %s, before the next player is let in',
  async (_, path, submit) => {
    let isSignedIn = false
    let finishDeletion = (): void => undefined
    const deletion = new Promise<void>((resolve) => {
      finishDeletion = resolve
    })
    const ports = earlierPlayersTake()
    const deleteAll = async (): Promise<void> => {
      await deletion
      await ports.takes.deleteAll()
    }
    const letIn = async (): Promise<ApiOutcome<Player>> => {
      isSignedIn = true
      return { ok: true, value: knownPlayer }
    }
    renderAppAt(
      path,
      stubApiClient({
        currentPlayer: async () => (isSignedIn ? knownPlayer : 'unreachable'),
        signIn: letIn,
        signUp: letIn,
      }),
      { recorderPorts: { ...ports, takes: { ...ports.takes, deleteAll } } },
    )
    const submitButton = await screen.findByRole('button', { name: submit })
    fillCredentials()

    await act(async () => void fireEvent.click(submitButton))
    const formWhileDeleting = screen.queryByRole('button', { name: submit })
    await act(async () => finishDeletion())
    await screen.findByRole('heading', { level: 1, name: es.shellNavigationToday() })

    expect([...ports.keptTakes.keys()]).toEqual([])
    expect(formWhileDeleting).not.toBeNull()
  },
)

const submitRefusedWith = async (
  refusal: ApiRefusal,
  path: string,
  submit: string,
): Promise<ReadonlyArray<string>> => {
  const recorderPorts = earlierPlayersTake()
  const refuse = async (): Promise<ApiOutcome<Player>> => ({ ok: false, refusal })
  renderAppAt(
    path,
    stubApiClient({ currentPlayer: failedSessionRead, signIn: refuse, signUp: refuse }),
    { recorderPorts },
  )
  const submitButton = await screen.findByRole('button', { name: submit })
  fillCredentials()

  await act(async () => void fireEvent.click(submitButton))
  await screen.findByRole('alert')

  return [...recorderPorts.keptTakes.keys()]
}

it.each(formsThatOpenASession)(
  'deletes the takes at a %s whose answer is lost, since it may have opened a session',
  async (_, path, submit) => {
    expect(await submitRefusedWith('Unexpected', path, submit)).toEqual([])
  },
)

it.each(formsThatOpenASession)(
  'keeps the takes at a %s the api refuses',
  async (_, path, submit) => {
    expect(await submitRefusedWith('InvalidCredentials', path, submit)).toEqual([
      'This is my home.',
    ])
  },
)

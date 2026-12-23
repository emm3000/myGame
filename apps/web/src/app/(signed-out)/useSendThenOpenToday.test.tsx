import { act, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { keepTakes } from '@/testing/fakeTakes.testSupport'
import { type FakeApi, refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  openSignIn,
  openSignUp,
  passwordField,
  press,
  signInButton,
  signUpButton,
  typeAccount,
  watchPageLoads,
} from './accountForms.testSupport'

type Answer = FakeApi['signInAnswer']

interface Form {
  readonly name: string
  readonly open: () => Promise<void>
  readonly button: () => HTMLElement
  readonly answering: (answer: Answer) => Partial<FakeApi>
}

const forms: ReadonlyArray<Form> = [
  {
    name: 'sign-in',
    open: openSignIn,
    button: signInButton,
    answering: (signInAnswer) => ({ signInAnswer }),
  },
  {
    name: 'sign-up',
    open: openSignUp,
    button: signUpButton,
    answering: (signUpAnswer) => ({ signUpAnswer }),
  },
]

const accept: Answer = () => Response.json({})

const refuse: Answer = () => refusedWith({ kind: 'InvalidCredentials' }, 401)

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

it.each(forms)('opens Today with a full page load after $name', async (form) => {
  const pageLoad = watchPageLoads()
  startFakeApi({ player: 'signedOut', ...form.answering(accept) })
  await form.open()
  fakeRouter.refresh.mockClear()
  typeAccount('next@example.com', 'password-1')

  await press(form.button())

  expect(pageLoad.mock.calls).toEqual([['/']])
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it.each(forms)('stays working after $name until Today opens', async (form) => {
  watchPageLoads()
  startFakeApi({ player: 'signedOut', ...form.answering(accept) })
  await form.open()
  typeAccount('next@example.com', 'password-1')

  await press(form.button())

  expect(form.button().getAttribute('aria-busy')).toBe('true')
})

it.each(forms)(
  'stays on the form of $name when the api refuses, and keeps what was typed',
  async (form) => {
    const pageLoad = watchPageLoads()
    startFakeApi({ player: 'signedOut', ...form.answering(refuse) })
    await form.open()
    typeAccount('next@example.com', 'password-1')

    await press(form.button())

    expect(screen.getByRole('alert')).toBeDefined()
    expect(pageLoad).not.toHaveBeenCalled()
    expect(passwordField()).toHaveProperty('value', 'password-1')
  },
)

it.each(forms)(
  'deletes a take stored after the form of $name drew, before Today opens',
  async (form) => {
    const pageLoad = watchPageLoads()
    startFakeApi({ player: 'signedOut', ...form.answering(accept) })
    const takes = keepTakes()
    await form.open()
    await screen.findByRole('heading', { level: 1 })
    takes.kept.add('This is my home.')
    const finishDeletion = takes.holdDeletion()
    typeAccount('next@example.com', 'password-1')

    await press(form.button())
    const pageLoadsWhileDeleting = pageLoad.mock.calls.length
    await act(async () => finishDeletion())
    await vi.waitFor(() => expect(pageLoad).toHaveBeenCalledOnce())

    expect(pageLoadsWhileDeleting).toBe(0)
    expect([...takes.kept]).toEqual([])
  },
)

it.each(forms)(
  'deletes the takes a failed session read kept, once $name is accepted',
  async (form) => {
    const pageLoad = watchPageLoads()
    const api = startFakeApi({ isStopped: true, ...form.answering(accept) })
    const takes = keepTakes('This is my home.')
    await form.open()
    api.isStopped = false
    typeAccount('next@example.com', 'password-1')

    await press(form.button())
    await vi.waitFor(() => expect(pageLoad).toHaveBeenCalledOnce())

    expect([...takes.kept]).toEqual([])
  },
)

it.each(forms)(
  'deletes the takes at a $name whose answer is lost, since it may have opened a session',
  async (form) => {
    startFakeApi({ isStopped: true })
    const takes = keepTakes('This is my home.')
    await form.open()
    typeAccount('next@example.com', 'password-1')

    await press(form.button())
    await screen.findByRole('alert')

    expect([...takes.kept]).toEqual([])
  },
)

it.each(forms)('keeps the takes at a $name the api refuses', async (form) => {
  const api = startFakeApi({ isStopped: true, ...form.answering(refuse) })
  const takes = keepTakes('This is my home.')
  await form.open()
  api.isStopped = false
  typeAccount('next@example.com', 'password-1')

  await press(form.button())
  await screen.findByRole('alert')

  expect([...takes.kept]).toEqual(['This is my home.'])
})

it.each(forms)(
  'puts the account of $name in the body of one request, and nowhere the browser keeps',
  async (form) => {
    watchPageLoads()
    const log = vi.spyOn(console, 'log')
    const error = vi.spyOn(console, 'error')
    const answer = vi.fn(accept)
    const api = startFakeApi({ player: 'signedOut', ...form.answering(answer) })
    await form.open()
    typeAccount('next@example.com', 'password-1')

    await press(form.button())

    const kept = JSON.stringify([
      api.asked,
      location.href,
      { ...localStorage },
      { ...sessionStorage },
    ])
    expect(answer.mock.calls).toEqual([
      [expect.objectContaining({ email: 'next@example.com', password: 'password-1' })],
    ])
    expect(kept).not.toMatch(/next@example|password-1/)
    expect([...log.mock.calls, ...error.mock.calls]).toEqual([])
  },
)

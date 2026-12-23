import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, type MockInstance, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { keepTakes } from '@/testing/fakeTakes.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openMe } from './openMe.testSupport'

let pageLoad: MockInstance<(url: string | URL) => void>

beforeEach(() => {
  pageLoad = vi.spyOn(window.location, 'replace').mockImplementation(() => undefined)
})

afterEach(() => {
  vi.restoreAllMocks()
})

const signOutButton = (): HTMLElement => screen.getByRole('button', { name: es.shellSignOut() })

const signOut = (): Promise<void> => act(async () => void fireEvent.click(signOutButton()))

const isWorking = (): boolean => signOutButton().getAttribute('aria-busy') === 'true'

const neverAnswered = (): Promise<Response> => new Promise(() => undefined)

it('opens the sign-in screen with a full page load, which leaves no page of the player', async () => {
  startFakeApi()
  await openMe()

  await signOut()

  expect(pageLoad.mock.calls).toEqual([['/sign-in']])
  expect(fakeRouter.push).not.toHaveBeenCalled()
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('sends one request at a double click', async () => {
  const answer = vi.fn(neverAnswered)
  startFakeApi({ signOutAnswer: answer })
  await openMe()

  await act(async () => {
    signOutButton().click()
    signOutButton().click()
  })

  expect(answer).toHaveBeenCalledOnce()
})

it('shows its button working while the api has not answered', async () => {
  startFakeApi({ signOutAnswer: neverAnswered })
  await openMe()

  await signOut()

  expect(isWorking()).toBe(true)
  expect(pageLoad).not.toHaveBeenCalled()
})

it('goes on working until the sign-in screen opens', async () => {
  startFakeApi()
  await openMe()

  await signOut()

  expect(pageLoad).toHaveBeenCalledOnce()
  expect(isWorking()).toBe(true)
})

it('stays on Me and says why when the api is stopped', async () => {
  const api = startFakeApi()
  await openMe()
  api.isStopped = true

  await signOut()

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(isWorking()).toBe(false)
  expect(pageLoad).not.toHaveBeenCalled()
})

it('leaves at a second press when the answer to the first was lost', async () => {
  const api = startFakeApi({
    signOutAnswer: () => {
      api.player = 'signedOut'
      throw new TypeError('Failed to fetch')
    },
  })
  await openMe()

  await signOut()
  const pageLoadsAfterLostAnswer = pageLoad.mock.calls.length
  await signOut()

  expect(pageLoadsAfterLostAnswer).toBe(0)
  expect(pageLoad.mock.calls).toEqual([['/sign-in']])
})

it('deletes every take at the press, before the api answers', async () => {
  startFakeApi({ signOutAnswer: neverAnswered })
  const takes = keepTakes('This is my home.', 'I like this town.')
  await openMe()

  await signOut()

  await vi.waitFor(() => expect([...takes.kept]).toEqual([]))
})

it('does not leave before the takes are deleted', async () => {
  startFakeApi()
  const takes = keepTakes('This is my home.')
  const finishDeletion = takes.holdDeletion()
  await openMe()

  await signOut()
  const pageLoadsWhileDeleting = pageLoad.mock.calls.length
  await act(async () => finishDeletion())
  await vi.waitFor(() => expect(pageLoad).toHaveBeenCalledOnce())

  expect(pageLoadsWhileDeleting).toBe(0)
  expect([...takes.kept]).toEqual([])
})

it('keeps the takes when Me opens', async () => {
  startFakeApi()
  const takes = keepTakes('This is my home.')

  await openMe()

  expect(signOutButton()).toBeDefined()
  expect([...takes.kept]).toEqual(['This is my home.'])
})

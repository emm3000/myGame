import { en, es } from '@mygame/catalog'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { type ComponentProps, createElement, type ReactElement, StrictMode } from 'react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import VerifyEmailPage, { metadata } from './page'

vi.mock('next/link', () => ({
  default: (props: ComponentProps<'a'>): ReactElement =>
    createElement('a', { ...props, onClick: (event) => event.preventDefault() }),
}))

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

const accepted = (): Response => new Response(null, { status: 204 })

const openLink = async (token?: string | string[]): Promise<void> => {
  const searchParams = Promise.resolve(token === undefined ? {} : { token })
  const page = await VerifyEmailPage({ searchParams })
  await act(async () => void render(<StrictMode>{page}</StrictMode>))
}

it('confirms the email of the link and offers Today', async () => {
  const verifyEmail = vi.fn(accepted)
  startFakeApi({ verifyEmailAnswer: verifyEmail })

  await openLink('link-token')

  expect(screen.getByRole('status').textContent).toBe(es.verificationVerifyVerified())
  expect(
    screen.getByRole('link', { name: es.verificationVerifyToToday() }).getAttribute('href'),
  ).toBe('/')
  expect(verifyEmail).toHaveBeenCalledWith({ token: 'link-token' })
})

it('posts the token once when React runs the effect twice', async () => {
  const verifyEmail = vi.fn(accepted)
  startFakeApi({ verifyEmailAnswer: verifyEmail })

  await openLink('link-token')

  expect(verifyEmail).toHaveBeenCalledOnce()
})

it('says the email is being confirmed while the api answers', async () => {
  startFakeApi({ verifyEmailAnswer: () => new Promise<Response>(() => undefined) })

  await openLink('link-token')

  expect(screen.getByRole('status').textContent).toBe(es.verificationVerifyVerifying())
})

it.each([
  ['es-ES', es, 'es'],
  ['en-US', en, 'en'],
] as const)(
  'says that the link is not valid in the language of a browser in %s, and offers sign-in',
  async (browser, catalog, language) => {
    vi.spyOn(navigator, 'language', 'get').mockReturnValue(browser)
    startFakeApi({ verifyEmailAnswer: () => refusedWith({ kind: 'TokenInvalid' }) })

    await openLink('refused-token')

    expect(screen.getByRole('alert').textContent).toBe(catalog.refusalTokenInvalid())
    expect(shownLinesDrawnAlone(catalog.refusalTokenInvalid(), language)).toHaveLength(1)
    expect(screen.getByRole('link', { name: catalog.authSignInTitle() }).getAttribute('href')).toBe(
      '/sign-in',
    )
  },
)

it('says the server did not answer when the api is stopped', async () => {
  startFakeApi({ isStopped: true })

  await openLink('link-token')

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it.each([
  ['no token', undefined],
  ['an empty token', ''],
  ['two tokens', ['first-token', 'second-token']],
])('says that a link with %s is not valid and asks the api nothing', async (_, token) => {
  const api = startFakeApi()

  await openLink(token)

  expect(screen.getByRole('alert').textContent).toBe(es.refusalTokenInvalid())
  expect(api.asked).toEqual([])
})

it('keeps the token out of browser storage, and tells no other address the link', async () => {
  startFakeApi()

  await openLink('link-token')

  expect(JSON.stringify({ ...localStorage, ...sessionStorage })).not.toContain('link-token')
  expect(document.cookie).not.toContain('link-token')
  expect(metadata.referrer).toBe('no-referrer')
})

it.each([
  ['Today, once confirmed,', accepted, es.verificationVerifyToToday()],
  ['sign-in, once refused,', () => refusedWith({ kind: 'TokenInvalid' }), es.authSignInTitle()],
])('opens %s with a full page load, so no old read sets the clock', async (_, answer, name) => {
  startFakeApi({ verifyEmailAnswer: answer })
  await openLink('link-token')

  const isOpenedByTheBrowser = fireEvent.click(screen.getByRole('link', { name }))

  expect(isOpenedByTheBrowser).toBe(true)
})

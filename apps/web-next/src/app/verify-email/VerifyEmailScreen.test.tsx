import { en, es } from '@mygame/catalog'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { StrictMode } from 'react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import { refusedWith, startFakeApi } from '@/testing/startFakeApi.testSupport'
import VerifyEmailPage, { metadata } from './page'

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

const accepted = (): Response => new Response(null, { status: 204 })

const refused = (): Response => refusedWith({ kind: 'TokenInvalid' })

const openLink = async (address: { token?: string | string[] }): Promise<void> => {
  const page = await VerifyEmailPage({
    params: Promise.resolve({}),
    searchParams: Promise.resolve(address),
  })
  await act(async () => void render(<StrictMode>{page}</StrictMode>))
}

it('confirms the email with the token of the link', async () => {
  const verifyEmail = vi.fn(accepted)
  startFakeApi({ verifyEmailAnswer: verifyEmail })

  await openLink({ token: 'link-token' })

  expect(screen.getByRole('status').textContent).toBe(es.verificationVerifyVerified())
  expect(verifyEmail).toHaveBeenCalledWith({ token: 'link-token' })
})

it('posts the token once when React runs the effect twice', async () => {
  const verifyEmail = vi.fn(accepted)
  startFakeApi({ verifyEmailAnswer: verifyEmail })

  await openLink({ token: 'link-token' })

  expect(verifyEmail).toHaveBeenCalledOnce()
})

it('says the email is being confirmed while the api answers', async () => {
  startFakeApi({ verifyEmailAnswer: () => new Promise<Response>(() => undefined) })

  await openLink({ token: 'link-token' })

  expect(screen.getByRole('status').textContent).toBe(es.verificationVerifyVerifying())
})

it.each([
  ['es-ES', 'Confirma tu correo', es.refusalTokenInvalid(), 'es'],
  ['en-US', 'Confirm your email', en.refusalTokenInvalid(), 'en'],
] as const)(
  'refuses a link in the language of a browser in %s',
  async (browser, title, refusalLine, language) => {
    vi.spyOn(navigator, 'language', 'get').mockReturnValue(browser)
    startFakeApi({ verifyEmailAnswer: refused })

    await openLink({ token: 'refused-token' })

    expect(screen.getByRole('heading', { level: 1 }).textContent).toBe(title)
    expect(screen.getByRole('alert').textContent).toBe(refusalLine)
    expect(shownLinesDrawnAlone(refusalLine, language)).toHaveLength(1)
  },
)

it('says the server did not answer when the api is stopped', async () => {
  startFakeApi({ isStopped: true })

  await openLink({ token: 'link-token' })

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
})

it.each([
  ['no token', {}],
  ['an empty token', { token: '' }],
  ['two tokens', { token: ['first-token', 'second-token'] }],
])('refuses a link with %s without asking the api', async (_, address) => {
  const api = startFakeApi()

  await openLink(address)

  expect(screen.getByRole('alert').textContent).toBe(es.refusalTokenInvalid())
  expect(api.asked).toEqual([])
})

it('keeps the token out of browser storage', async () => {
  startFakeApi()

  await openLink({ token: 'link-token' })

  const kept = JSON.stringify([{ ...localStorage }, { ...sessionStorage }, document.cookie])
  expect(kept).not.toContain('link-token')
})

it('tells the browser never to send the address of the page, which holds the token', () => {
  expect(metadata.referrer).toBe('no-referrer')
})

it.each([
  ['Today once the email is confirmed', accepted, es.verificationVerifyToToday(), '/'],
  ['sign-in once the link is refused', refused, es.authSignInTitle(), '/sign-in'],
])('opens %s with a full page load, so no old read sets the clock', async (_, answer, name, to) => {
  startFakeApi({ verifyEmailAnswer: answer })
  await openLink({ token: 'link-token' })
  const link = screen.getByRole('link', { name })

  const isOpenedByTheBrowser = fireEvent.click(link)

  expect(link.getAttribute('href')).toBe(to)
  expect(isOpenedByTheBrowser).toBe(true)
})

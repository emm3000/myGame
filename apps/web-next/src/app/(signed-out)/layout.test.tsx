import { es } from '@mygame/catalog'
import { act, screen } from '@testing-library/react'
import { renderToString } from 'react-dom/server'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { keepTakes } from '@/testing/fakeTakes.testSupport'
import { openSignedOut } from '@/testing/openSignedOut.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import ForgotPasswordPage from './forgot-password/page'
import SignedOutLayout from './layout'
import SignInPage from './sign-in/page'
import SignUpPage from './sign-up/page'

const pages = [
  ['/sign-in', SignInPage, es.authSignInTitle()],
  ['/sign-up', SignUpPage, es.authSignUpTitle()],
  ['/forgot-password', ForgotPasswordPage, es.passwordResetRequestTitle()],
] as const

beforeEach(() => {
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('es-ES')
})

afterEach(() => {
  vi.restoreAllMocks()
})

it.each(pages)('sends a signed-in visitor of %s to Today', async (_, Page) => {
  startFakeApi()

  await expect(openSignedOut(Page)).rejects.toThrow('redirected to /')
})

it.each(pages)('draws the form of %s for a visitor with no session', async (_, Page, title) => {
  startFakeApi({ player: 'signedOut' })

  await openSignedOut(Page)

  expect(screen.getByRole('heading', { level: 1, name: title })).toBeDefined()
})

it.each(pages)('draws the form of %s while the api is stopped', async (_, Page, title) => {
  startFakeApi({ isStopped: true })

  await openSignedOut(Page)

  expect(screen.getByRole('heading', { level: 1, name: title })).toBeDefined()
})

it("asks the api once who the visitor is, with the visitor's cookie", async () => {
  const api = startFakeApi({ player: 'signedOut' })

  await openSignedOut(SignInPage)

  expect(api.asked).toEqual(['http://api.test/auth/session'])
  expect(api.cookies).toEqual(['session=open-session'])
})

it('deletes the takes before the form draws when there is no session', async () => {
  startFakeApi({ player: 'signedOut' })
  const takes = keepTakes('This is my home.')
  const finishDeletion = takes.holdDeletion()
  await openSignedOut(SignInPage)
  const formWhileDeleting = screen.queryByRole('heading', { level: 1 })

  await act(async () => finishDeletion())

  expect(formWhileDeleting).toBeNull()
  expect(await screen.findByRole('heading', { level: 1 })).toBeDefined()
  expect([...takes.kept]).toEqual([])
})

it('forgets the pages of the last player when there is no session, so Back cannot draw them', async () => {
  startFakeApi({ player: 'signedOut' })

  await openSignedOut(SignInPage)

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
})

it.each([
  ['the api is stopped', { isStopped: true }],
  ['the api answers a server error', { sessionStatus: 500 }],
])('keeps the takes when %s', async (_, start) => {
  startFakeApi(start)
  const takes = keepTakes('This is my home.')

  await openSignedOut(SignInPage)

  expect([...takes.kept]).toEqual(['This is my home.'])
})

it('sends no form from the server, so a password cannot be sent before the page is ready', async () => {
  startFakeApi({ isStopped: true })

  const html = renderToString(await SignedOutLayout({ children: <SignInPage /> }))

  expect(html).not.toContain('<form')
})

it.each(pages)('names the app in the panel of %s', async (_, Page) => {
  startFakeApi({ player: 'signedOut' })

  await openSignedOut(Page)

  const panel = screen.getByRole('heading', { level: 1 }).closest('section')
  expect(panel?.textContent).toContain('Townword')
})

it.each([
  ['/sign-in', SignInPage],
  ['/sign-up', SignUpPage],
])('says in the panel of %s what the app is for', async (_, Page) => {
  startFakeApi({ player: 'signedOut' })

  await openSignedOut(Page)

  const panel = screen.getByRole('heading', { level: 1 }).closest('section')
  expect(panel?.textContent).toContain('Aprende el inglés que usas cada día.')
})

it.each(pages)('uses no medieval word and no image on %s', async (_, Page) => {
  startFakeApi({ player: 'signedOut' })

  await openSignedOut(Page)

  expect(document.body.textContent).not.toMatch(/feudo|vadoalto|señor|reino/i)
  expect(document.querySelector('img')).toBeNull()
})

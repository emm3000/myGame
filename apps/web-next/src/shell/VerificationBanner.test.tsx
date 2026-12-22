import { en, es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { shownLinesDrawnAlone } from '@/copy/lineDrawnAlone.testSupport'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { fakeRouter, goTo } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import {
  type FakeApi,
  knownLearner,
  knownPlayer,
  startFakeApi,
} from '@/testing/startFakeApi.testSupport'

const startUnconfirmed = (start: Partial<FakeApi> = {}): FakeApi =>
  startFakeApi({ player: { ...knownPlayer, emailVerified: false }, ...start })

const banner = (): HTMLElement | null =>
  screen.queryByRole('region', { name: es.verificationBannerLine() })

const resendButton = (): HTMLElement =>
  screen.getByRole('button', { name: es.verificationBannerResend() })

const resendsIn = ({ asked }: FakeApi): ReadonlyArray<string> =>
  asked.filter((address) => address === '/api/auth/verify-email/resend')

it('is drawn as one line at the foot for a player whose email is not confirmed', async () => {
  startUnconfirmed()

  await openSignedIn('/')

  expect(banner()?.textContent).toBe(
    `${es.verificationBannerLine()}${es.verificationBannerResend()}`,
  )
  expect(screen.getByRole('main').contains(banner())).toBe(false)
})

it('is not drawn once the email is confirmed', async () => {
  startFakeApi()

  await openSignedIn('/')

  expect(screen.getByRole('navigation')).toBeDefined()
  expect(banner()).toBeNull()
})

it.each(['/reviews', '/learn/lessons/lesson-1', '/placement'])(
  'is not drawn on the task screen %s and comes back on a tab',
  async (address) => {
    startUnconfirmed()
    await openSignedIn(address)
    const bannerOnTheTask = banner()

    act(() => goTo('/learn'))

    expect(bannerOnTheTask).toBeNull()
    expect(banner()).not.toBeNull()
  },
)

it('swaps its line for the confirmation of a resend', async () => {
  startUnconfirmed()
  await openSignedIn('/')

  fireEvent.click(resendButton())

  expect((await screen.findByRole('status')).textContent).toBe(es.verificationBannerSent())
  expect(screen.queryByText(es.verificationBannerLine())).toBeNull()
})

it('offers the resend again after a resend', async () => {
  startUnconfirmed()
  await openSignedIn('/')

  fireEvent.click(resendButton())
  await screen.findByRole('status')

  expect(resendButton().hasAttribute('aria-disabled')).toBe(false)
})

it('reads the screen again after an accepted resend', async () => {
  startUnconfirmed()
  await openSignedIn('/')

  fireEvent.click(resendButton())
  await screen.findByRole('status')

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
})

it('still reads as sent after a task', async () => {
  startUnconfirmed()
  await openSignedIn('/')
  fireEvent.click(resendButton())
  await screen.findByRole('status')

  act(() => goTo('/reviews'))
  act(() => goTo('/'))

  expect(screen.getByRole('status').textContent).toBe(es.verificationBannerSent())
})

it('sends one resend for a double click', async () => {
  const api = startUnconfirmed({ resendAnswer: () => new Promise(() => undefined) })
  await openSignedIn('/')

  act(() => {
    resendButton().click()
    resendButton().click()
  })

  expect(resendsIn(api)).toHaveLength(1)
  expect(resendButton().getAttribute('aria-disabled')).toBe('true')
})

it('says why the api refused to resend', async () => {
  startUnconfirmed({ resendAnswer: () => Response.json({ kind: 'MailNotSent' }, { status: 503 }) })
  await openSignedIn('/')

  fireEvent.click(resendButton())

  expect((await screen.findByRole('alert')).textContent).toBe('No hemos podido enviarlo.')
})

it('reads nothing again after a refused resend', async () => {
  startUnconfirmed({ resendAnswer: () => Response.json({ kind: 'MailNotSent' }, { status: 503 }) })
  await openSignedIn('/')

  fireEvent.click(resendButton())
  await screen.findByRole('alert')

  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('says the api could not be reached when it does not answer', async () => {
  const api = startUnconfirmed()
  await openSignedIn('/')
  api.isStopped = true

  fireEvent.click(resendButton())

  expect((await screen.findByRole('alert')).textContent).toBe(es.refusalUnexpected())
})

it.each<[string, CopyLanguage, typeof en | typeof es, 'en' | 'es']>([
  [
    'Spanish for an es player in the English phase',
    { scaffold: 'es', chromePhase: 'english' },
    es,
    'es',
  ],
  ['English under none', { scaffold: 'none', chromePhase: 'english' }, en, 'en'],
])('is drawn in %s', async (_player, copyLanguage, catalog, language) => {
  startUnconfirmed({ learner: { ...knownLearner, ...copyLanguage } })

  await openSignedIn('/')

  expect(shownLinesDrawnAlone(catalog.verificationBannerLine(), language)).toHaveLength(1)
  expect(shownLinesDrawnAlone(catalog.verificationBannerResend(), language)).toHaveLength(1)
})

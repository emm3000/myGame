import { en, es } from '@mygame/catalog'
import type { LearnerOverview } from '@mygame/contracts'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, stubApiClient } from '../auth/stubApiClient.testSupport'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'
import { shownLinesDrawnAlone } from '../town/lineDrawnAlone.testSupport'

const unverifiedPlayer = { ...knownPlayer, emailVerified: false }

const unverifiedClientResending = (
  resendVerification: ApiClient['resendVerification'],
): ApiClient => stubApiClient({ currentPlayer: async () => unverifiedPlayer, resendVerification })

const resendButton = (): Promise<HTMLElement> =>
  screen.findByRole('button', { name: es.verificationBannerResend() })

it('shows the banner to a player whose email is not verified', async () => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => unverifiedPlayer }))

  expect(await screen.findByText(es.verificationBannerLine())).toBeDefined()
  expect(await resendButton()).toBeDefined()
})

const unverifiedReading = (town: ApiClient['town']): ApiClient =>
  stubApiClient({ currentPlayer: async () => unverifiedPlayer, town })

it('draws no banner at / until the town read answers', async () => {
  renderAppAt(
    '/',
    unverifiedReading(() => new Promise(() => {})),
  )
  await screen.findByText(es.townLoading())

  expect(screen.queryByRole('region', { name: es.verificationBannerLine() })).toBeNull()
})

it("draws the banner on the town's naming", async () => {
  renderAppAt(
    '/town',
    unverifiedReading(async () => ({ ok: false, refusal: 'TownNotFound', error: undefined })),
  )
  await screen.findByRole('textbox')

  expect(screen.getByRole('region', { name: es.verificationBannerLine() })).toBeDefined()
})

it('draws the banner over a failed town read', async () => {
  renderAppAt(
    '/',
    unverifiedReading(async () => ({ ok: false, refusal: 'Unexpected', error: undefined })),
  )
  await screen.findByRole('button', { name: es.townTryAgain() })

  expect(screen.getByRole('region', { name: es.verificationBannerLine() })).toBeDefined()
})

it.each(['/reviews', '/learn/lessons/lesson-1', '/placement', '/learn/check/1/8'])(
  'draws no banner on the task screen %s',
  async (path) => {
    renderAppAt(path, stubApiClient({ currentPlayer: async () => unverifiedPlayer }))
    await screen.findByRole('main')

    expect(screen.queryByRole('region', { name: es.verificationBannerLine() })).toBeNull()
  },
)

it.each(['/reviews', '/learn/lessons/lesson-1'])(
  'draws the banner again on a tab opened from %s',
  async (path) => {
    const router = renderAppAt(path, stubApiClient({ currentPlayer: async () => unverifiedPlayer }))
    await screen.findByRole('main')

    await act(() => router.navigate({ to: '/learn' }))

    expect(screen.getByRole('region', { name: es.verificationBannerLine() })).toBeDefined()
  },
)

it('still reads a resend as sent after a task', async () => {
  const router = renderAppAt(
    '/',
    unverifiedClientResending(async () => undefined),
  )
  fireEvent.click(await resendButton())
  await screen.findByText(es.verificationBannerSent())

  await act(() => router.navigate({ to: '/reviews' }))
  expect(screen.queryByText(es.verificationBannerSent())).toBeNull()
  await act(() => router.navigate({ to: '/' }))

  expect(screen.getByText(es.verificationBannerSent())).toBeDefined()
})

it('draws the unconfirmed mail as one line at the foot', async () => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => unverifiedPlayer }))

  const line = await screen.findByRole('region', { name: es.verificationBannerLine() })
  const main = screen.getByRole('main')

  expect(line.textContent).toBe(`${es.verificationBannerLine()}${es.verificationBannerResend()}`)
  expect(main.contains(line)).toBe(false)
  expect(main.compareDocumentPosition(line)).toBe(Node.DOCUMENT_POSITION_FOLLOWING)
})

it('swaps the line for the confirmation of a resend', async () => {
  renderAppAt(
    '/',
    unverifiedClientResending(async () => undefined),
  )

  fireEvent.click(await resendButton())
  await screen.findByRole('status')

  expect(screen.queryByText(es.verificationBannerLine())).toBeNull()
})

it('shows no banner once the email is verified', async () => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => knownPlayer }))

  await screen.findByRole('heading', { level: 1, name: es.shellNavigationToday() })

  expect(screen.queryByText(es.verificationBannerLine())).toBeNull()
  expect(screen.queryByRole('button', { name: es.verificationBannerResend() })).toBeNull()
})

it('sends one resend per click', async () => {
  let resends = 0
  renderAppAt(
    '/',
    unverifiedClientResending(() => {
      resends += 1
      return new Promise<ApiRefusal | undefined>(() => {})
    }),
  )
  const button = await resendButton()

  act(() => {
    button.click()
    button.click()
  })

  expect(resends).toBe(1)
  expect((await resendButton()).getAttribute('aria-disabled')).toBe('true')
})

it('confirms a resend the api accepted', async () => {
  renderAppAt(
    '/',
    unverifiedClientResending(async () => undefined),
  )

  fireEvent.click(await resendButton())

  expect((await screen.findByRole('status')).textContent).toBe(es.verificationBannerSent())
  expect((await resendButton()).hasAttribute('aria-disabled')).toBe(false)
})

it('shows the refusal line when the new link cannot be sent', async () => {
  renderAppAt(
    '/',
    unverifiedClientResending(async () => 'MailNotSent'),
  )

  fireEvent.click(await resendButton())

  expect((await screen.findByRole('alert')).textContent).toBe('No hemos podido enviarlo.')
})

it('names its resend apart from the password reset form', async () => {
  renderAppAt('/', stubApiClient({ currentPlayer: async () => unverifiedPlayer }))

  await resendButton()

  expect(screen.queryByRole('button', { name: es.passwordResetRequestSubmit() })).toBeNull()
})

const unverifiedIn = (language: Pick<LearnerOverview, 'scaffold' | 'chromePhase'>): ApiClient =>
  stubApiClient({
    currentPlayer: async () => ({ ...unverifiedPlayer, ...language }),
    learner: learnerReadIn(language),
  })

it('keeps the banner in Spanish for an es player in the English phase', async () => {
  renderAppAt('/', unverifiedIn({ scaffold: 'es', chromePhase: 'english' }))

  expect(await screen.findByText(es.verificationBannerLine())).toBeDefined()
  expect(shownLinesDrawnAlone(es.verificationBannerLine(), 'es')).toHaveLength(1)
  expect(shownLinesDrawnAlone(es.verificationBannerResend(), 'es')).toHaveLength(1)
})

it('draws the banner in English under none', async () => {
  renderAppAt('/', unverifiedIn({ scaffold: 'none', chromePhase: 'english' }))

  expect(await screen.findByText(en.verificationBannerLine())).toBeDefined()
  expect(shownLinesDrawnAlone(en.verificationBannerLine(), 'en')).toHaveLength(1)
  expect(shownLinesDrawnAlone(en.verificationBannerResend(), 'en')).toHaveLength(1)
})

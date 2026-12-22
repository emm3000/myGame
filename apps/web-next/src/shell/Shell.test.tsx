import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, knownPlayer, startFakeApi } from '@/testing/startFakeApi.testSupport'

const firstPlayer = { ...knownPlayer, emailVerified: false }

const secondPlayer = { ...firstPlayer, id: '9b2d7f10-3c5e-4a6b-8d1f-7e0a9c8b6d54' }

const readAgain = (): Promise<void> => act(async () => fakeRouter.refresh())

it('forgets the resend of the player before when another one signs in', async () => {
  const api = startFakeApi({ player: firstPlayer })
  await openSignedIn('/')
  fireEvent.click(screen.getByRole('button', { name: es.verificationBannerResend() }))
  await screen.findByText(es.verificationBannerSent())
  api.player = secondPlayer

  await readAgain()

  expect(screen.queryByText(es.verificationBannerSent())).toBeNull()
  expect(screen.getByText(es.verificationBannerLine())).toBeDefined()
})

it('moves no ring between the words of two players', async () => {
  const api = startFakeApi({
    player: firstPlayer,
    learner: { ...knownLearner, learning: { retainedWords: { count: 1, total: 5 } } },
  })
  await openSignedIn('/')
  api.player = secondPlayer
  api.learner = {
    ...knownLearner,
    learning: { retainedWords: { count: 3, total: 5 } },
    readAt: '2026-11-10T09:01:00.000Z',
  }

  await readAgain()

  expect(screen.getByRole('img').getAttribute('aria-label')).toBe('3 de 5 palabras aprendidas')
  expect(screen.getByRole('img').querySelectorAll('[data-registers="ring"]')).toHaveLength(0)
})

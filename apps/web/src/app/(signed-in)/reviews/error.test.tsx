import { es } from '@mygame/catalog'
import { act, fireEvent, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { startFakeApi } from '@/testing/startFakeApi.testSupport'
import ReviewsCrashed from './error'

const openCrashed = (retry: () => void): Promise<void> =>
  openSignedIn('/reviews', async () => <ReviewsCrashed retry={retry} />)

const retryButton = (): HTMLElement => screen.getByRole('button', { name: es.reviewRetry() })

const pressRetry = (): Promise<void> => act(async () => void fireEvent.click(retryButton()))

it('says under the title that the reviews could not be read', async () => {
  startFakeApi()

  await openCrashed(vi.fn())

  expect(screen.getByRole('heading', { level: 1, name: es.reviewTitle() })).toBeDefined()
  expect(screen.getByRole('alert').textContent).toBe(es.reviewFailed())
})

it('reads the screen again at a try', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openCrashed(retry)

  await pressRetry()

  expect(retry).toHaveBeenCalledOnce()
})

it('reads the screen again when the player comes back to the tab', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openCrashed(retry)

  await comeBackToTheTab()

  expect(retry).toHaveBeenCalledOnce()
})

it('says the reviews are being read while a try is unanswered', async () => {
  startFakeApi()
  await openCrashed(vi.fn())
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await pressRetry()

  expect(retryButton().getAttribute('aria-busy')).toBe('true')
  expect(screen.getByText(es.reviewLoading())).toBeDefined()
})

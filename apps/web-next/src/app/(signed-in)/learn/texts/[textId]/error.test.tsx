import { en, es } from '@mygame/catalog'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import type { CopyLanguage } from '@/copy/playerCopyOf'
import { comeBackToTheTab } from '@/testing/comeBackToTheTab.testSupport'
import { openSignedIn } from '@/testing/openSignedIn.testSupport'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import TextFailed from './error'

const openFailed = (retry: () => void = vi.fn()): Promise<void> =>
  openSignedIn('/learn/texts/text-1', async () => <TextFailed retry={retry} />)

const tryAgainButton = (): HTMLElement => screen.getByRole('button', { name: es.lessonsTryAgain() })

const tryAgain = (): Promise<void> => act(async () => void fireEvent.click(tryAgainButton()))

it.each<[string, CopyLanguage, typeof en | typeof es]>([
  ['Spanish', { scaffold: 'es', chromePhase: 'scaffold' }, es],
  ['English', { scaffold: 'none', chromePhase: 'english' }, en],
])('says that something failed, under the title of Learn, in %s', async (_case, language, copy) => {
  startFakeApi({ learner: { ...knownLearner, ...language } })

  await openFailed()

  const main = within(screen.getByRole('main'))
  expect(main.getByRole('heading', { level: 1 }).textContent).toBe(copy.shellNavigationLearn())
  expect(main.getByRole('alert').textContent).toBe(copy.refusalUnexpected())
})

it('reads the text again at a try', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await tryAgain()

  expect(retry).toHaveBeenCalledOnce()
})

it('reads the text again when the player comes back to the tab', async () => {
  startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)

  await comeBackToTheTab()

  expect(retry).toHaveBeenCalledOnce()
})

it('reads nothing at a try while the api is stopped', async () => {
  const api = startFakeApi()
  const retry = vi.fn()
  await openFailed(retry)
  api.isStopped = true

  await tryAgain()

  expect(retry).not.toHaveBeenCalled()
})

it('shows its button working while a try is unanswered', async () => {
  startFakeApi()
  await openFailed()
  vi.stubGlobal('fetch', () => new Promise(() => undefined))

  await tryAgain()

  expect(tryAgainButton().getAttribute('aria-busy')).toBe('true')
})

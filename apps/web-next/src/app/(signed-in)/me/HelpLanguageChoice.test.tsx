import { en, es } from '@mygame/catalog'
import type { Scaffold } from '@mygame/contracts'
import { act, screen, within } from '@testing-library/react'
import { startTransition } from 'react'
import { expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import {
  type FakeApi,
  knownLearner,
  knownPlayer,
  startFakeApi,
} from '@/testing/startFakeApi.testSupport'
import { openMe, pick, pickedRadios, radio } from './openMe.testSupport'

const store = (api: FakeApi, scaffold: Scaffold): Response => {
  const chromePhase = scaffold === 'es' ? 'scaffold' : 'english'
  api.player = { ...knownPlayer, scaffold, chromePhase, scaffoldVersion: 1 }
  api.learner = { ...knownLearner, scaffold, chromePhase, scaffoldVersion: 1 }
  return Response.json(api.player)
}

const startWithAnswer = (
  answer: () => Response | Promise<Response>,
): { readonly api: FakeApi; readonly change: ReturnType<typeof vi.fn> } => {
  const change = vi.fn((_request: unknown) => answer())
  return { api: startFakeApi({ changeScaffoldAnswer: change }), change }
}

const startHeld = (): {
  readonly change: ReturnType<typeof vi.fn>
  readonly accept: () => void
} => {
  let answer = (_response: Response): void => undefined
  const held = new Promise<Response>((resolve) => {
    answer = resolve
  })
  const { api, change } = startWithAnswer(() => held)
  return { change, accept: () => answer(store(api, 'none')) }
}

const group = (): HTMLElement => screen.getByRole('group', { name: es.scaffoldLabel() })

it.each([
  ['es', es.scaffoldEs()],
  ['none', es.scaffoldNone()],
] as const)('marks the stored help language, %s', async (scaffold, line) => {
  startFakeApi({ player: { ...knownPlayer, scaffold } })

  await openMe()

  expect(pickedRadios()).toContain(line)
  expect(screen.getByText(es.settingsCardsKept())).toBeDefined()
})

const pickNoneThenSpanish = (): Promise<void> =>
  act(async () => {
    radio(es.scaffoldNone()).click()
    radio(es.scaffoldEs()).click()
  })

it('sends only the first of two quick picks', async () => {
  const { change } = startHeld()
  await openMe()

  await pickNoneThenSpanish()

  expect(change.mock.calls).toEqual([[{ scaffold: 'none' }]])
})

it('marks the first of two quick picks, the one that was sent', async () => {
  startHeld()
  await openMe()

  await pickNoneThenSpanish()

  expect(pickedRadios()).toContain(es.scaffoldNone())
})

it('marks the new pick while it is saved', async () => {
  startHeld()
  await openMe()

  await pick(es.scaffoldNone())

  expect(pickedRadios()).toContain(es.scaffoldNone())
})

it('holds the choice while a pick is saved', async () => {
  startHeld()
  await openMe()

  await pick(es.scaffoldNone())

  expect(group().getAttribute('aria-disabled')).toBe('true')
})

it('goes on saying Saving until the screens are read in the new language', async () => {
  const { api } = startWithAnswer(() => store(api, 'none'))
  await openMe()
  let finishReading = (): void => undefined
  const reading = new Promise<void>((resolve) => {
    finishReading = resolve
  })
  fakeRouter.refresh.mockImplementation(() => startTransition(() => reading))

  await pick(es.scaffoldNone())
  const saidWhileReading = screen.getByRole('status').textContent
  const pickedWhileReading = pickedRadios()
  await act(async () => finishReading())

  expect(saidWhileReading).toBe(es.settingsSaving())
  expect(pickedWhileReading).toContain(es.scaffoldNone())
  expect(screen.getByRole('status').textContent).toBe(es.settingsSaved())
})

it('draws Me and the bar in the new language once it is saved', async () => {
  const { api } = startWithAnswer(() => store(api, 'none'))
  await openMe()

  await pick(es.scaffoldNone())

  expect(screen.getByRole('heading', { level: 1, name: en.settingsTitle() })).toBeDefined()
  expect(pickedRadios()).toContain(en.scaffoldNone())
  const bar = within(screen.getByRole('navigation'))
  expect(bar.getByRole('link', { name: en.shellNavigationToday() })).toBeDefined()
})

it('says Saving, then Saved, in a status region that was there before the pick', async () => {
  const { accept } = startHeld()
  await openMe()
  const status = screen.getByRole('status')
  const said = [status.textContent]

  await pick(es.scaffoldNone())
  said.push(status.textContent)
  await act(async () => accept())
  said.push(status.textContent)

  expect(said).toEqual(['', es.settingsSaving(), en.settingsSaved()])
  expect(screen.getByRole('status')).toBe(status)
})

it('keeps the focus on the picked radio while it is saved and after', async () => {
  const { accept } = startHeld()
  await openMe()
  const none = radio(es.scaffoldNone())
  none.focus()

  await pick(es.scaffoldNone())
  const focusedWhileSaving = document.activeElement
  await act(async () => accept())

  expect(screen.getByRole('status').textContent).toBe(en.settingsSaved())
  expect([focusedWhileSaving, document.activeElement]).toEqual([none, none])
  expect(none.closest(':disabled')).toBeNull()
})

it('marks the stored one again and says why when the api is stopped', async () => {
  const api = startFakeApi()
  await openMe()
  api.isStopped = true

  await pick(es.scaffoldNone())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(pickedRadios()).toContain(es.scaffoldEs())
  expect(screen.getByRole('status').textContent).toBe('')
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

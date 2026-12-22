import { en, es } from '@mygame/catalog'
import type { Placement } from '@mygame/contracts'
import { act, screen } from '@testing-library/react'
import { startTransition } from 'react'
import { expect, it, vi } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { type FakeApi, knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  button,
  closedWithoutScores,
  firstBandAsked,
  openPlacement,
  press,
} from './openPlacement.testSupport'

const neverAnswer = (): Promise<Response> => new Promise(() => undefined)

const refuse = (): Response => new Response(null, { status: 409 })

const startOffered = (start: Partial<FakeApi> = {}): FakeApi =>
  startFakeApi({ placement: { kind: 'offered' }, ...start })

const answerWith =
  (api: FakeApi, placement: Placement): (() => Response) =>
  () => {
    api.placement = placement
    return Response.json(placement)
  }

const eachChoice = [
  { sent: es.placementStart(), held: es.placementSkip() },
  { sent: es.placementSkip(), held: es.placementStart() },
]

it('says what the placement is, with a way to take it and a way to skip it', async () => {
  startOffered()

  await openPlacement()

  expect(screen.getByText(es.placementOfferedLine())).toBeDefined()
  expect(screen.getByText(es.placementOfferedSkipLine())).toBeDefined()
  expect(button(es.placementStart())).toBeDefined()
  expect(button(es.placementSkip())).toBeDefined()
})

it.each(['both', 'english'] as const)('stays in Spanish in the %s phase', async (chromePhase) => {
  startOffered({ learner: { ...knownLearner, chromePhase } })

  await openPlacement()

  expect(screen.getByRole('heading', { level: 1, name: es.placementTitle() })).toBeDefined()
  expect(screen.getByText(es.placementOfferedLine())).toBeDefined()
  expect(button(es.placementSkip())).toBeDefined()
})

it('is in English without Spanish help', async () => {
  startOffered({ learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' } })

  await openPlacement()

  expect(screen.getByRole('heading', { level: 1, name: en.placementTitle() })).toBeDefined()
  expect(screen.getByText(en.placementOfferedLine())).toBeDefined()
  expect(button(en.placementStart())).toBeDefined()
})

it('asks the first word of the band once it is taken', async () => {
  const api = startOffered()
  api.beginPlacementAnswer = answerWith(api, firstBandAsked)
  await openPlacement()

  await press(es.placementStart())

  expect(screen.getByRole('heading', { name: 'house' })).toBeDefined()
  expect(screen.getByText(es.placementProgress({ number: 1, total: 2 }))).toBeDefined()
})

it('has nothing left to take once it is skipped, and reads the learner again', async () => {
  const api = startOffered()
  api.skipPlacementAnswer = answerWith(api, closedWithoutScores)
  await openPlacement()
  api.asked.length = 0

  await press(es.placementSkip())

  expect(screen.getByText(es.placementClosedNone())).toBeDefined()
  expect(api.asked).toEqual([
    '/api/placement/skip',
    'http://api.test/placement',
    'http://api.test/auth/session',
    'http://api.test/learner',
  ])
})

it.each(eachChoice)('holds $held and says why while $sent sends', async ({ sent, held }) => {
  startOffered({ beginPlacementAnswer: neverAnswer, skipPlacementAnswer: neverAnswer })
  await openPlacement()

  await press(sent)

  expect(button(sent).getAttribute('aria-busy')).toBe('true')
  expect(screen.getAllByText(es.placementSending())).toHaveLength(1)
  expect(button(held).getAttribute('aria-disabled')).toBe('true')
  expect(screen.getByText(es.placementWaitForOther())).toBeDefined()
})

it.each(eachChoice)('sends only $sent when both are pressed together', async ({ sent, held }) => {
  const api = startOffered({
    beginPlacementAnswer: neverAnswer,
    skipPlacementAnswer: neverAnswer,
  })
  await openPlacement()
  api.asked.length = 0

  await act(async () => {
    button(sent).click()
    button(held).click()
  })
  await press(sent)
  await press(held)

  expect(api.asked).toHaveLength(1)
  expect(button(sent).getAttribute('aria-busy')).toBe('true')
})

it('draws the placement taken in another tab when the api refuses the start', async () => {
  const api = startOffered({ beginPlacementAnswer: refuse })
  await openPlacement()
  api.placement = firstBandAsked

  await press(es.placementStart())

  expect(screen.getByRole('heading', { name: 'house' })).toBeDefined()
  expect(screen.queryByRole('alert')).toBeNull()
})

it('goes on working, with no reason yet, while a refused placement is read again', async () => {
  startOffered({ beginPlacementAnswer: refuse })
  await openPlacement()
  fakeRouter.refresh.mockImplementation(() =>
    startTransition(() => new Promise<void>(() => undefined)),
  )

  await press(es.placementStart())

  expect(fakeRouter.refresh).toHaveBeenCalledOnce()
  expect(button(es.placementStart()).getAttribute('aria-busy')).toBe('true')
  expect(screen.queryByRole('alert')).toBeNull()
})

it('says why and reads nothing again when the api is stopped', async () => {
  const api = startOffered()
  await openPlacement()
  api.isStopped = true

  await press(es.placementStart())

  expect(screen.getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(button(es.placementStart()).getAttribute('aria-disabled')).toBeNull()
  expect(fakeRouter.refresh).not.toHaveBeenCalled()
})

it('forgets the reason at the next try', async () => {
  const api = startOffered()
  await openPlacement()
  api.isStopped = true
  await press(es.placementStart())
  api.isStopped = false
  api.beginPlacementAnswer = vi.fn(neverAnswer)

  await press(es.placementStart())

  expect(api.beginPlacementAnswer).toHaveBeenCalledOnce()
  expect(screen.queryByRole('alert')).toBeNull()
})

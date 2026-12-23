import { es } from '@mygame/catalog'
import type { Placement } from '@mygame/contracts'
import { act, screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import { fakeRouter } from '@/testing/fakeNavigation.testSupport'
import { type FakeApi, startFakeApi } from '@/testing/startFakeApi.testSupport'
import {
  choose,
  closedWithoutScores,
  closedWithScores,
  firstBandAsked,
  openPlacement,
  press,
  secondBandAsked,
} from './openPlacement.testSupport'

const startThenAnswer = (before: Placement, after: Placement): FakeApi => {
  const answer = (): Response => {
    api.placement = after
    return Response.json(after)
  }
  const api = startFakeApi({
    placement: before,
    beginPlacementAnswer: answer,
    skipPlacementAnswer: answer,
    answerPlacementAnswer: answer,
  })
  return api
}

const sendFirstBand = async (): Promise<void> => {
  await choose('casa')
  await press(es.placementNext())
  await choose('agua')
  await press(es.placementSendBand({ band: 1 }))
}

it('draws no sign-out', async () => {
  startFakeApi({ placement: { kind: 'offered' } })

  await openPlacement()

  expect(screen.queryByRole('button', { name: es.shellSignOut() })).toBeNull()
})

it('moves the focus to the first word once the placement is taken', async () => {
  startThenAnswer({ kind: 'offered' }, firstBandAsked)
  await openPlacement()

  await press(es.placementStart())

  expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'house' }))
})

it('moves the focus to the next word of the band', async () => {
  startFakeApi({ placement: firstBandAsked })
  await openPlacement()
  await choose('casa')

  await press(es.placementNext())

  expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'water' }))
})

it('moves the focus to the first word of the next band once a band is sent', async () => {
  startThenAnswer(firstBandAsked, secondBandAsked)
  await openPlacement()

  await sendFirstBand()

  expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'road' }))
})

it('moves the focus to the result once the last band is sent', async () => {
  startThenAnswer(firstBandAsked, closedWithScores)
  await openPlacement()

  await sendFirstBand()

  expect(document.activeElement).toBe(
    screen.getByRole('heading', { name: es.placementResultTitle() }),
  )
})

it('moves the focus to the closed line once the placement is skipped', async () => {
  startThenAnswer({ kind: 'offered' }, closedWithoutScores)
  await openPlacement()

  await press(es.placementSkip())

  expect(document.activeElement).toBe(screen.getByText(es.placementClosedNone()).closest('p'))
})

it('moves the focus to the first word when a refused start finds the placement taken', async () => {
  const api = startFakeApi({
    placement: { kind: 'offered' },
    beginPlacementAnswer: () => new Response(null, { status: 409 }),
  })
  await openPlacement()
  api.placement = firstBandAsked

  await press(es.placementStart())

  expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'house' }))
})

it('moves the focus to the next band when another tab sent the one shown', async () => {
  const api = startFakeApi({ placement: firstBandAsked })
  await openPlacement()
  api.placement = secondBandAsked

  await act(async () => fakeRouter.refresh())

  expect(document.activeElement).toBe(screen.getByRole('heading', { name: 'road' }))
})

it('leaves the focus where it was when a placement already begun is opened', async () => {
  startFakeApi({ placement: firstBandAsked })

  await openPlacement()

  expect(document.activeElement).toBe(document.body)
})

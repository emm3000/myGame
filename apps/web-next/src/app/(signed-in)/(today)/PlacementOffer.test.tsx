import { es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { type FakeApi, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openToday } from './openToday.testSupport'

const canDoNow = (): HTMLElement => screen.getByRole('region', { name: es.todayCanDoNow() })

it('offers the placement under one heading', async () => {
  startFakeApi({ placement: { kind: 'offered' } })

  await openToday()

  const link = within(canDoNow()).getByRole('link', { name: es.placementOfferLink() })
  expect(link.getAttribute('href')).toBe('/placement')
  expect(within(canDoNow()).getAllByRole('heading')).toHaveLength(1)
})

it('offers to go on with a placement already started', async () => {
  startFakeApi({
    placement: {
      kind: 'asking',
      band: 1,
      items: [{ wordId: 'river', word: 'river', choices: [{ choiceId: 'a', gloss: 'río' }] }],
      scores: [],
    },
  })

  await openToday()

  expect(
    within(canDoNow()).getByRole('link', { name: es.placementOfferResumeLink() }),
  ).toBeDefined()
})

it.each<[string, Partial<FakeApi>]>([
  ['once the placement is closed', { placement: { kind: 'closed', scores: [] } }],
  ['when the placement could not be read', { placementStatus: 500 }],
])('is not drawn %s, and the rest of Today is', async (_reason, start) => {
  startFakeApi({ placement: { kind: 'offered' }, ...start })

  await openToday()

  expect(screen.getByRole('region', { name: es.todayStartHere() })).toBeDefined()
  expect(screen.queryByRole('region', { name: es.todayCanDoNow() })).toBeNull()
})

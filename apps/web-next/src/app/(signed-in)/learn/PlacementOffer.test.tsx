import { es } from '@mygame/catalog'
import type { Placement } from '@mygame/contracts'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { type FakeApi, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { openLearn, secondLessonNext, shownLesson } from './openLearn.testSupport'

const started: Placement = {
  kind: 'asking',
  band: 1,
  items: [{ wordId: 'river', word: 'river', choices: [{ choiceId: 'a', gloss: 'río' }] }],
  scores: [],
}

it.each<[string, Placement, string]>([
  ['offers the placement', { kind: 'offered' }, es.placementOfferLink()],
  ['offers to go on with a placement already started', started, es.placementOfferResumeLink()],
])('%s under its own heading', async (_case, placement, label) => {
  startFakeApi({ learner: secondLessonNext(), placement })

  await openLearn()

  const offer = within(screen.getByRole('region', { name: es.placementTitle() }))
  expect(offer.getByRole('heading', { level: 2 }).textContent).toBe(es.placementTitle())
  expect(offer.getByRole('link', { name: label }).getAttribute('href')).toBe('/placement')
})

it.each<[string, Partial<FakeApi>]>([
  ['once the placement is closed', { placement: { kind: 'closed', scores: [] } }],
  [
    'when the placement could not be read',
    { placement: { kind: 'offered' }, placementStatus: 500 },
  ],
])('is not drawn %s, and the rest of Learn is', async (_reason, start) => {
  startFakeApi({ learner: secondLessonNext(), ...start })

  await openLearn()

  expect(shownLesson(2)).toBeDefined()
  expect(screen.queryByRole('region', { name: es.placementTitle() })).toBeNull()
})

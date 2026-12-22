import { en, es } from '@mygame/catalog'
import { screen, within } from '@testing-library/react'
import { expect, it } from 'vitest'
import { knownLearner, startFakeApi } from '@/testing/startFakeApi.testSupport'
import { closedWithoutScores, closedWithScores, openPlacement } from './openPlacement.testSupport'

const bandLines = (): ReadonlyArray<string | null> =>
  screen.getAllByRole('listitem').map(({ textContent }) => textContent)

it('shows the score of each band and whether it is placed out, as the api says', async () => {
  startFakeApi({ placement: closedWithScores })

  await openPlacement()

  expect(bandLines()).toEqual([
    `${es.placementResultBand({ band: 1, score: 21 })}${es.placementPlacedOut()}`,
    `${es.placementResultBand({ band: 2, score: 30 })}${es.placementNotPlacedOut()}`,
  ])
})

it('is in English without Spanish help', async () => {
  startFakeApi({
    learner: { ...knownLearner, scaffold: 'none', chromePhase: 'english' },
    placement: closedWithScores,
  })

  await openPlacement()

  expect(bandLines()[0]).toBe(
    `${en.placementResultBand({ band: 1, score: 21 })}${en.placementPlacedOut()}`,
  )
})

it('says there is none to take when it closed with no score', async () => {
  startFakeApi({ placement: closedWithoutScores })

  await openPlacement()

  expect(screen.getByText(es.placementClosedNone())).toBeDefined()
  expect(within(screen.getByRole('main')).queryByRole('list')).toBeNull()
})

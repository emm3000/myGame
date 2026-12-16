import { en, es } from '@mygame/catalog'
import type { TownNewsItem } from '@mygame/contracts'
import { screen } from '@testing-library/react'
import { expect, it } from 'vitest'
import type { ApiClient } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'
import { learnerReadIn } from '../learner/learnerReadIn.testSupport'
import { linesDrawnAlone } from '../town/lineDrawnAlone.testSupport'

const spanishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'scaffold' }
const bothPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'both' }
const englishPhase: CopyLanguage = { scaffold: 'es', chromePhase: 'english' }
const noScaffold: CopyLanguage = { scaffold: 'none', chromePhase: 'english' }

const servingNewsIn = (
  language: CopyLanguage,
  items: ReadonlyArray<TownNewsItem> = [],
): ApiClient =>
  stubApiClient({
    currentPlayer: async () => knownPlayer,
    learner: learnerReadIn(language),
    townNews: async () => ({ ok: true, value: { items: [...items] } }),
  })

const linesReading = (text: string): Promise<ReadonlyArray<HTMLElement>> =>
  screen.findAllByText((_, element) => element?.textContent === text)

const farmFinished: TownNewsItem = {
  kind: 'buildingWorkFinished',
  params: { building: 'farm', level: 3 },
  occurredAt: knownTown.readAt,
}

const homesStopped: TownNewsItem = {
  kind: 'buildingWorkStopped',
  params: { building: 'homes', level: 3, refund: { money: 0, food: 40, power: 0, material: 0 } },
  occurredAt: knownTown.readAt,
}

const newsTitled = (name: string): Promise<HTMLElement> =>
  screen.findByRole('heading', { level: 1, name })

it('titles the news in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/town/news', servingNewsIn(spanishPhase))

  expect(await newsTitled(es.newsTitle())).toBeDefined()
})

it('titles the news in English over Spanish in the both phase', async () => {
  renderAppAt('/town/news', servingNewsIn(bothPhase))

  expect(await newsTitled(`${en.newsTitle()} ${es.newsTitle()}`)).toBeDefined()
})

it('titles the news in English alone in the English phase', async () => {
  renderAppAt('/town/news', servingNewsIn(englishPhase))

  expect(await newsTitled(en.newsTitle())).toBeDefined()
})

it('titles the news in English under none', async () => {
  renderAppAt('/town/news', servingNewsIn(noScaffold))

  expect(await newsTitled(en.newsTitle())).toBeDefined()
})

it('writes the news of a finished place in English alone in the English phase', async () => {
  renderAppAt('/town/news', servingNewsIn(englishPhase, [farmFinished]))

  const line = en.reportNewsBuildingWorkFinished({ place: en.namesPlacesFarm(), level: 3 })

  expect(await linesDrawnAlone(line, 'en')).toHaveLength(1)
})

it('writes the refund of a stopped work in English over Spanish in the both phase', async () => {
  renderAppAt('/town/news', servingNewsIn(bothPhase, [homesStopped]))

  const refund = (catalog: typeof en | typeof es): string =>
    catalog.reportNewsRefund({
      amounts: catalog.townAmount({ amount: '40', resource: catalog.namesTownResourcesFood() }),
    })

  expect(await linesReading(`${refund(en)} ${refund(es)}`)).not.toHaveLength(0)
})

it('writes no news in English under none', async () => {
  renderAppAt('/town/news', servingNewsIn(noScaffold))

  expect(await linesReading(en.newsNone())).not.toHaveLength(0)
})

it('writes no news in Spanish alone in the Spanish phase', async () => {
  renderAppAt('/town/news', servingNewsIn(spanishPhase))

  expect(await linesDrawnAlone(es.newsNone(), 'es')).toHaveLength(1)
})

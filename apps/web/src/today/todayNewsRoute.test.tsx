import { es } from '@mygame/catalog'
import type { Report, TownNewsItem, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, assert, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { type RenderOptions, renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'
import {
  answeringOnDemand,
  neverAnswering,
  refusedRead,
} from '../design-system/loadingSkeleton.testSupport'
import type { AppRouter } from '../router'
import { formatLocalDay } from '../time/formatLocalDay'

const readAt = Date.parse(knownTown.readAt)

beforeEach(() => {
  vi.useFakeTimers({ now: readAt })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const secondsAfterRead = (seconds: number): string =>
  new Date(readAt + seconds * 1000).toISOString()

const minutesAgo = (minutes: number): string => secondsAfterRead(-minutes * 60)

const site = { region: 1, area: 3, site: 12 }
const fortyFood = { money: 0, food: 40, power: 0, material: 0 }

const farmBuilt: TownNewsItem = {
  kind: 'buildingWorkFinished',
  params: { building: 'farm', level: 3 },
  occurredAt: minutesAgo(5),
}
const jobBack: TownNewsItem = {
  kind: 'jobBack',
  params: { site, pay: fortyFood },
  occurredAt: minutesAgo(10),
}
const trucksHired: TownNewsItem = {
  kind: 'hiringDelivered',
  params: { hire: 'truck', count: 3 },
  occurredAt: minutesAgo(20),
}
const homesBuilt: TownNewsItem = {
  kind: 'buildingWorkFinished',
  params: { building: 'homes', level: 2 },
  occurredAt: minutesAgo(30),
}

const farmLine = 'Granja: ahora en nivel 3.'
const homesLine = 'Hogares: ahora en nivel 2.'
const trucksLine = 'Contrataste 3 camiones.'

const reportOf = (...news: ReadonlyArray<TownNewsItem>): Report => ({
  dueCount: 0,
  readFirst: [],
  nextDueAt: null,
  readAt: knownTown.readAt,
  due: [],
  news: [...news],
})

const servedAt = (at: string, ...news: ReadonlyArray<TownNewsItem>): Report => ({
  ...reportOf(...news),
  readAt: at,
})

const reading = (
  ...reports: ReadonlyArray<Report>
): ReturnType<typeof vi.fn<ApiClient['report']>> => {
  const report = vi.fn<ApiClient['report']>()
  for (const answer of reports) {
    report.mockResolvedValueOnce({ ok: true, value: answer })
  }
  return report.mockResolvedValue({ ok: true, value: reports.at(-1) ?? reportOf() })
}

const showToday = async (
  report: ApiClient['report'],
  overrides: Partial<ApiClient> = {},
  options?: RenderOptions,
): Promise<AppRouter> => {
  const router = renderAppAt(
    '/',
    stubApiClient({ currentPlayer: async () => knownPlayer, report, ...overrides }),
    options,
  )
  await passSeconds(0)
  return router
}

const servingTown = (town: () => TownOverview): Pick<ApiClient, 'town'> => ({
  town: async () => ({ ok: true, value: town() }),
})

const queryNews = (): HTMLElement | null =>
  screen.queryByRole('region', { name: es.reportNewsTitle() })

const news = (): HTMLElement => screen.getByRole('region', { name: es.reportNewsTitle() })

const eventTexts = (): ReadonlyArray<string | null> =>
  within(news())
    .getAllByRole('listitem')
    .map(({ textContent }) => textContent)

const closeButton = (): HTMLElement => screen.getByRole('button', { name: es.reportNewsClose() })

const closeNews = async (): Promise<void> => {
  fireEvent.click(closeButton())
  await passSeconds(0)
}

const focusWindow = async (): Promise<void> => {
  act(() => {
    window.dispatchEvent(new Event('focus'))
  })
  await passSeconds(0)
}

const firstCardTitle = (): HTMLElement =>
  screen.getByRole('heading', { level: 2, name: es.todayStartHere() })

it('draws the Town News not yet closed, each event with its instant', async () => {
  await showToday(reading(reportOf(farmBuilt, jobBack)))

  expect(eventTexts()).toEqual([
    `Hoy, 09:55${farmLine}`,
    'Hoy, 09:50Tu equipo volvió de la región 1, zona 3, sitio 12.Pago: 40 de comida',
  ])
})

it('draws the three newest events', async () => {
  await showToday(reading(reportOf(farmBuilt, jobBack, trucksHired, homesBuilt)))

  expect(eventTexts()).toHaveLength(3)
  expect(within(news()).queryByText(homesLine)).toBeNull()
})

it('draws no Town News while every event is closed', async () => {
  await showToday(reading(reportOf()))

  expect(firstCardTitle()).toBeDefined()
  expect(queryNews()).toBeNull()
})

it('draws no Town News while the first read is on its way', async () => {
  await showToday(neverAnswering)

  expect(firstCardTitle()).toBeDefined()
  expect(queryNews()).toBeNull()
})

it('opens all the news by a door', async () => {
  const router = await showToday(reading(reportOf(farmBuilt)))

  fireEvent.click(within(news()).getByRole('link', { name: es.reportNewsAll() }))
  await passSeconds(0)

  expect(router.state.location.pathname).toBe('/town/news')
})

const isBefore = (earlier: Element, later: Element): boolean =>
  (earlier.compareDocumentPosition(later) & Node.DOCUMENT_POSITION_FOLLOWING) !== 0

it('draws the gains, then the news, between the first card and the next levels', async () => {
  await showToday(
    reading(reportOf(farmBuilt)),
    servingTown(() => ({ ...knownTown, away: { gained: fortyFood } })),
  )

  const inOrder = [
    firstCardTitle(),
    screen.getByRole('region', { name: es.todayGained() }),
    news(),
    screen.getByRole('region', { name: es.todayCanDoNow() }),
  ]

  expect(
    inOrder.slice(1).map((later, index) => {
      const earlier = inOrder[index]
      assert(earlier !== undefined)
      return isBefore(earlier, later)
    }),
  ).toEqual([true, true, true])
})

const occurredAt = minutesAgo(1)

const achievements: ReadonlyArray<TownNewsItem> = [
  { ...farmBuilt, occurredAt },
  { kind: 'lessonStudied', params: { lessonId: 'lesson-1' }, occurredAt },
  {
    kind: 'skillEarned',
    params: { lessonId: 'lesson-1', resource: 'food', ratePercent: 5 },
    occurredAt,
  },
  { kind: 'becameCity', occurredAt },
]

const plainEvents: ReadonlyArray<TownNewsItem> = [
  {
    kind: 'buildingWorkStopped',
    params: { building: 'homes', level: 3, refund: fortyFood },
    occurredAt,
  },
  { kind: 'lessonStopped', params: { lessonId: 'lesson-1' }, occurredAt },
  trucksHired,
  {
    kind: 'hiringStopped',
    params: { hire: 'worker', delivered: 2, stopped: 3, refund: fortyFood },
    occurredAt,
  },
  jobBack,
  { kind: 'jobCalledBack', params: { site, pay: fortyFood }, occurredAt },
  { kind: 'cleanUpDone', params: { site, reward: fortyFood }, occurredAt },
  { kind: 'cleanUpFailed', params: { site }, occurredAt },
]

const eventRow = (): HTMLElement => within(news()).getByRole('listitem')

const named = (item: TownNewsItem): [string, TownNewsItem] => [item.kind, item]

it.each(achievements.map(named))('draws %s as a peach block with the seal', async (_kind, item) => {
  await showToday(reading(reportOf(item)))

  const block = within(eventRow()).getByRole('region')

  expect(block.dataset.hue).toBe('peach')
  expect(block.querySelector('[data-icon="seal"]')).not.toBeNull()
})

it.each(plainEvents.map(named))('draws %s as a plain row', async (_kind, item) => {
  await showToday(reading(reportOf(item)))

  expect(within(eventRow()).queryByRole('region')).toBeNull()
  expect(eventRow().querySelector('[data-icon="seal"]')).toBeNull()
})

it('drops the events and the achievements once the news is closed', async () => {
  await showToday(reading(reportOf(farmBuilt, trucksHired)))

  await closeNews()

  expect(queryNews()).toBeNull()
  expect(screen.queryByText(farmLine)).toBeNull()
  expect(screen.queryByText(trucksLine)).toBeNull()
})

it('moves the focus to the first card once the news is closed', async () => {
  await showToday(reading(reportOf(farmBuilt)))

  closeButton().focus()
  await closeNews()

  expect(document.activeElement).toBe(firstCardTitle())
})

interface HeldClose {
  readonly closeReport: ReturnType<typeof vi.fn<ApiClient['closeReport']>>
  readonly answer: (refusal: ApiRefusal | undefined) => Promise<void>
}

const heldClose = (): HeldClose => {
  let resolveClose: (refusal: ApiRefusal | undefined) => void = () => undefined
  return {
    closeReport: vi.fn<ApiClient['closeReport']>(
      () =>
        new Promise((resolve) => {
          resolveClose = resolve
        }),
    ),
    answer: (refusal) => act(async () => resolveClose(refusal)),
  }
}

it('posts the close once on a double click', async () => {
  const { closeReport, answer } = heldClose()
  await showToday(reading(reportOf(farmBuilt)), { closeReport }, { isStrict: true })

  act(() => {
    fireEvent.click(closeButton())
    fireEvent.click(closeButton())
  })
  await answer(undefined)

  expect(closeReport).toHaveBeenCalledTimes(1)
})

it('closes up to the readAt of the Report drawn at the click', async () => {
  const closeReport = vi.fn<ApiClient['closeReport']>(async () => undefined)
  await showToday(
    reading(
      servedAt(minutesAgo(25), homesBuilt),
      servedAt(minutesAgo(15), trucksHired, homesBuilt),
    ),
    { closeReport },
  )
  await focusWindow()

  await closeNews()

  expect(closeReport.mock.calls).toEqual([[minutesAgo(15)]])
})

it('posts no close before the player asks for it', async () => {
  const { closeReport } = heldClose()

  await showToday(reading(reportOf(farmBuilt)), { closeReport }, { isStrict: true })

  expect(closeButton()).toBeDefined()
  expect(closeReport).not.toHaveBeenCalled()
})

it('waits on the close while it is on its way', async () => {
  await showToday(reading(reportOf(farmBuilt)), { closeReport: heldClose().closeReport })

  await closeNews()

  expect(closeButton().getAttribute('aria-busy')).toBe('true')
})

it('keeps the news beside the refusal of a close', async () => {
  await showToday(reading(reportOf(farmBuilt)), { closeReport: async () => 'Unexpected' })

  closeButton().focus()
  await closeNews()

  expect(within(news()).getByText(farmLine)).toBeDefined()
  expect(within(news()).getByRole('alert').textContent).toBe(es.refusalUnexpected())
  expect(document.activeElement).toBe(closeButton())
})

it('drops the refusal of a close while the next one is on its way', async () => {
  const held = heldClose()
  held.closeReport.mockResolvedValueOnce('Unexpected')
  await showToday(reading(reportOf(farmBuilt)), { closeReport: held.closeReport })
  await closeNews()

  await closeNews()

  expect(within(news()).queryByRole('alert')).toBeNull()
})

it('draws the news that came after the last close', async () => {
  await showToday(reading(servedAt(minutesAgo(25), homesBuilt), reportOf(farmBuilt)))
  await closeNews()

  await focusWindow()

  expect(eventTexts()).toEqual([`Hoy, 09:55${farmLine}`])
})

it('never brings the closed news back from a read sent before the close', async () => {
  const report = reading(servedAt(minutesAgo(3), farmBuilt))
  await showToday(report)
  const late = answeringOnDemand(servedAt(minutesAgo(2), farmBuilt))
  report.mockImplementation(late.read)
  await focusWindow()

  await closeNews()
  late.answer()
  await passSeconds(0)

  expect(queryNews()).toBeNull()
})

it('never brings the closed news back from a read answered during the close', async () => {
  const { closeReport, answer } = heldClose()
  await showToday(reading(servedAt(minutesAgo(3), farmBuilt), servedAt(minutesAgo(2), farmBuilt)), {
    closeReport,
  })
  await closeNews()
  await focusWindow()

  await answer(undefined)

  expect(queryNews()).toBeNull()
})

it('posts the close while a read of the news hangs', async () => {
  const closeReport = vi.fn<ApiClient['closeReport']>(async () => undefined)
  const report = reading(reportOf(farmBuilt))
  await showToday(report, { closeReport })
  report.mockImplementation(neverAnswering)
  await focusWindow()

  await closeNews()

  expect(closeReport).toHaveBeenCalledTimes(1)
  expect(queryNews()).toBeNull()
})

it('draws the news of a focus read while an earlier read hangs', async () => {
  const report = vi
    .fn<ApiClient['report']>()
    .mockImplementationOnce(neverAnswering)
    .mockResolvedValue({ ok: true, value: reportOf(farmBuilt) })
  await showToday(report)

  await focusWindow()

  expect(within(news()).getByText(farmLine)).toBeDefined()
})

it('draws only the event that came after the drawn Report from a read answered after the close', async () => {
  const report = reading(servedAt(minutesAgo(15), trucksHired))
  await showToday(report)
  const late = answeringOnDemand(reportOf(farmBuilt, trucksHired))
  report.mockImplementation(late.read)
  await focusWindow()
  await closeNews()

  late.answer()
  await passSeconds(0)

  expect(eventTexts()).toEqual([`Hoy, 09:55${farmLine}`])
})

it('keeps the event that came after the Report drawn at the click once the close answers', async () => {
  const { closeReport, answer } = heldClose()
  await showToday(
    reading(servedAt(minutesAgo(15), trucksHired), reportOf(farmBuilt, trucksHired)),
    { closeReport },
  )
  await closeNews()
  await focusWindow()

  await answer(undefined)

  expect(closeReport.mock.calls).toEqual([[minutesAgo(15)]])
  expect(eventTexts()).toEqual([`Hoy, 09:55${farmLine}`])
})

it('closes the event that came after the last close on the next ask', async () => {
  const closeReport = vi.fn<ApiClient['closeReport']>(async () => undefined)
  await showToday(
    reading(servedAt(minutesAgo(15), trucksHired), servedAt(minutesAgo(2), farmBuilt)),
    { closeReport },
  )
  await closeNews()
  await focusWindow()

  await closeNews()

  expect(closeReport.mock.calls).toEqual([[minutesAgo(15)], [minutesAgo(2)]])
  expect(queryNews()).toBeNull()
})

it('drops a Report older than the one drawn', async () => {
  const late = answeringOnDemand(servedAt(minutesAgo(15), trucksHired))
  const report = reading(reportOf(farmBuilt, trucksHired)).mockImplementationOnce(late.read)
  await showToday(report)
  await focusWindow()

  late.answer()
  await passSeconds(0)

  expect(within(news()).getByText(farmLine)).toBeDefined()
})

const goTo = async (router: AppRouter, to: '/' | '/town'): Promise<void> => {
  await act(() => router.navigate({ to }))
  await passSeconds(0)
}

it('sends no read of the news once the player leaves Today', async () => {
  const late = answeringOnDemand(reportOf(farmBuilt))
  const report = vi.fn<ApiClient['report']>(late.read)
  const router = await showToday(report, {}, { isStrict: true })
  await focusWindow()
  await goTo(router, '/town')
  report.mockClear()

  late.answer()
  await focusWindow()

  expect(report).not.toHaveBeenCalled()
})

it('posts no close once the player leaves Today', async () => {
  const report = reading(reportOf(farmBuilt))
  const closeReport = vi.fn<ApiClient['closeReport']>(async () => undefined)
  const router = await showToday(report, { closeReport }, { isStrict: true })
  const late = answeringOnDemand(reportOf(farmBuilt))
  report.mockImplementation(late.read)
  await focusWindow()
  await closeNews()
  await goTo(router, '/town')
  closeReport.mockClear()

  late.answer()
  await passSeconds(0)

  expect(closeReport).not.toHaveBeenCalled()
})

const farmWork: TownOverview = {
  ...knownTown,
  work: {
    ...knownTown.work,
    slot: {
      building: 'farm',
      level: 3,
      cost: fortyFood,
      startsAt: secondsAfterRead(-60),
      finishesAt: secondsAfterRead(30),
    },
  },
}

it('reads the news again when a work finishes', async () => {
  const town = (): TownOverview =>
    Date.now() < readAt + 30_000 ? farmWork : { ...knownTown, readAt: secondsAfterRead(30) }
  await showToday(reading(reportOf(), reportOf(farmBuilt)), servingTown(town))
  expect(queryNews()).toBeNull()

  await passSeconds(30)

  expect(within(news()).getByText(farmLine)).toBeDefined()
})

it('reads the news once while nothing finishes', async () => {
  const report = reading(reportOf(farmBuilt))
  await showToday(report, {}, { isStrict: true })

  await passSeconds(180)

  expect(report).toHaveBeenCalledTimes(1)
})

it('says a failed read of the news with a way to read it again', async () => {
  const report = vi
    .fn<ApiClient['report']>()
    .mockImplementationOnce(refusedRead)
    .mockResolvedValue({ ok: true, value: reportOf(farmBuilt) })
  await showToday(report)
  expect(within(news()).getByRole('alert').textContent).toBe(es.refusalUnexpected())

  fireEvent.click(within(news()).getByRole('button', { name: es.townTryAgain() }))
  await passSeconds(0)

  expect(within(news()).getByText(farmLine)).toBeDefined()
})

it('keeps the news drawn when a later read fails', async () => {
  const report = reading(reportOf(farmBuilt))
  await showToday(report)
  report.mockImplementation(refusedRead)

  await focusWindow()

  expect(within(news()).getByText(farmLine)).toBeDefined()
  expect(within(news()).queryByRole('alert')).toBeNull()
})

it("dates an event by the server's read on a device clock a day ahead", async () => {
  vi.setSystemTime(readAt + 24 * 60 * 60_000)

  await showToday(reading(reportOf(farmBuilt)))

  expect(within(news()).getByText(es.timeToday({ time: '09:55' }))).toBeDefined()
})

it("turns an event's day at local midnight", async () => {
  const lateRead = '2026-11-10T22:50:00.000Z'
  const lateEvent = { ...farmBuilt, occurredAt: '2026-11-10T22:30:00.000Z' }
  vi.setSystemTime(Date.parse(lateRead))
  await showToday(
    reading({ ...reportOf(lateEvent), readAt: lateRead }),
    servingTown(() => ({ ...knownTown, readAt: new Date().toISOString() })),
  )
  expect(within(news()).getByText(es.timeToday({ time: '23:30' }))).toBeDefined()

  await passSeconds(20 * 60)

  const day = formatLocalDay(es, new Date(lateEvent.occurredAt))
  expect(within(news()).getByText(`${day}, 23:30`)).toBeDefined()
})

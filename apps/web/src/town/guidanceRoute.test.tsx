import { es } from '@mygame/catalog'
import type { TipKind, TownOverview } from '@mygame/contracts'
import { act, fireEvent, screen, within } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'
import type { ApiClient, ApiRefusal } from '../api/apiClient'
import { renderAppAt } from '../auth/renderAppAt.testSupport'
import { knownPlayer, knownTown, stubApiClient } from '../auth/stubApiClient.testSupport'

beforeEach(() => {
  vi.useFakeTimers({ now: new Date(knownTown.readAt) })
})

afterEach(() => {
  vi.useRealTimers()
})

const passSeconds = async (seconds: number): Promise<void> => {
  await act(() => vi.advanceTimersByTimeAsync(seconds * 1000))
}

const showTown = async (
  tip: TownOverview['tip'],
  overrides: Partial<ApiClient> = {},
): Promise<void> => {
  renderAppAt(
    '/town',
    stubApiClient({
      currentPlayer: async () => knownPlayer,
      town: async () => ({ ok: true, value: { ...knownTown, tip } }),
      ...overrides,
    }),
  )
  await passSeconds(0)
}

const heldAnswer = (): {
  readonly answer: Promise<ApiRefusal | undefined>
  readonly release: (refusal: ApiRefusal | undefined) => void
} => {
  let release: (refusal: ApiRefusal | undefined) => void = () => undefined
  const answer = new Promise<ApiRefusal | undefined>((resolve) => {
    release = resolve
  })
  return { answer, release }
}

const rereadOnce = async (): Promise<void> => {
  await passSeconds(60)
}

const tipLine = es.townTipWaitingList()

it('shows a tip once and never again after close', async () => {
  const markTipSeen = vi.fn(async (_tip: TipKind): Promise<ApiRefusal | undefined> => undefined)
  await showTown('waitingList', { markTipSeen })

  expect(screen.getByRole('region', { name: es.townTipTitle() })).toBeDefined()
  fireEvent.click(screen.getByRole('button', { name: es.townTipClose() }))
  await rereadOnce()

  expect(screen.queryByText(tipLine)).toBeNull()
  expect(markTipSeen.mock.calls).toEqual([['waitingList']])
})

it('closes a tip once on a double click', async () => {
  const held = heldAnswer()
  const markTipSeen = vi.fn((_tip: TipKind) => held.answer)
  await showTown('waitingList', { markTipSeen })
  const close = screen.getByRole('button', { name: es.townTipClose() })

  act(() => {
    fireEvent.click(close)
    fireEvent.click(close)
  })
  held.release(undefined)
  await passSeconds(0)

  expect(markTipSeen).toHaveBeenCalledTimes(1)
})

it('marks a tip seen again on the next read when the api could not be reached', async () => {
  const markTipSeen = vi
    .fn(async (_tip: TipKind): Promise<ApiRefusal | undefined> => undefined)
    .mockResolvedValueOnce('Unexpected')
  await showTown('waitingList', { markTipSeen })

  fireEvent.click(screen.getByRole('button', { name: es.townTipClose() }))
  await passSeconds(0)
  await rereadOnce()
  await rereadOnce()

  expect(markTipSeen.mock.calls).toEqual([['waitingList'], ['waitingList']])
})

it('sends no second close on a read while the first still waits', async () => {
  const held = heldAnswer()
  const markTipSeen = vi.fn((_tip: TipKind) => held.answer)
  await showTown('waitingList', { markTipSeen })

  fireEvent.click(screen.getByRole('button', { name: es.townTipClose() }))
  await rereadOnce()
  held.release('Unexpected')
  await passSeconds(0)

  expect(markTipSeen).toHaveBeenCalledTimes(1)
})

it('moves focus to the stocks a closed tip sat under', async () => {
  await showTown('waitingList')

  fireEvent.click(screen.getByRole('button', { name: es.townTipClose() }))

  expect(document.activeElement?.textContent).toBe(es.townStocks())
})

it.each<[TipKind, () => string]>([
  ['people', es.townTipPeople],
  ['seasons', es.townTipSeasons],
  ['waitingList', es.townTipWaitingList],
  ['office', es.townTipOffice],
  ['jobs', es.townTipJobs],
  ['fullStore', es.townTipFullStore],
])('shows the %s tip by its own line', async (tip, line) => {
  await showTown(tip)

  const note = screen.getByRole('region', { name: es.townTipTitle() })
  expect(within(note).getByText(line())).toBeDefined()
})

it('shows no tip while the read names none', async () => {
  await showTown(null)

  expect(screen.queryByRole('region', { name: es.townTipTitle() })).toBeNull()
})

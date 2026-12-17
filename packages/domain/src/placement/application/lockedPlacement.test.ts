import { assert, describe, expect, it } from 'vitest'
import { signedUpAccountsOf } from '#account/testing/signedUpAccountsOf'
import { inMemoryBandStarts } from '#learning/curriculum/testing/inMemoryBandStarts'
import { inMemoryLessons } from '#learning/curriculum/testing/inMemoryLessons'
import { firstItemsRandom } from '#platform/testing/firstItemsRandom'
import { inMemoryUnitOfWork } from '#platform/testing/inMemoryUnitOfWork'
import { Instant } from '#time/Instant'
import type { PlacementStores } from '../domain/PlacementStores'
import type { PlacementItem } from '../domain/PlacementView'
import { inMemoryPlacements } from '../testing/inMemoryPlacements'
import { placementContentOf, placementWordsOfBand } from '../testing/placementWords'
import { AnswerPlacement } from './AnswerPlacement'
import { BeginPlacement } from './BeginPlacement'
import { ReadPlacement } from './ReadPlacement'
import { SkipPlacement } from './SkipPlacement'

const ana = 'player-ana'

const firstSignInAt = Instant.fromEpochMilliseconds(Date.parse('2026-12-12T09:00:00Z'))

const { words, bands } = placementContentOf([
  { band: 1, words: placementWordsOfBand(1, 30) },
  { band: 2, words: placementWordsOfBand(2, 30) },
])

const signedUpLearner = () => {
  const touched: Array<string> = []
  const placements = inMemoryPlacements([])
  const stores: PlacementStores = {
    accounts: {
      ...signedUpAccountsOf([ana]),
      lockPlayer: async (playerId) => {
        touched.push(`lock ${playerId}`)
      },
    },
    placements: {
      ...placements,
      placementOf: (playerId) => {
        touched.push('placement')
        return placements.placementOf(playerId)
      },
    },
    bandStarts: inMemoryBandStarts([]),
  }
  const dependencies = {
    unitOfWork: inMemoryUnitOfWork(stores),
    lessons: { ...inMemoryLessons([], []), ...words, ...bands },
    random: firstItemsRandom,
    clock: { now: () => firstSignInAt },
  }
  const firstTouchesOf = async <T>(work: () => Promise<T>) => {
    touched.length = 0
    const answered = await work()
    return { answered, firstTouches: touched.slice(0, 2) }
  }
  return { dependencies, firstTouchesOf }
}

const rightAnswerOf = ({ wordId, word, choices }: PlacementItem) => ({
  wordId,
  choiceId: choices.find(({ gloss }) => gloss === `gloss-${word}`)?.choiceId ?? 'missing',
})

const lockedThenRead = [`lock ${ana}`, 'placement']

describe("the placement inside the player's lock", () => {
  it("placement begins, answers and skips inside the player's lock", async () => {
    const taking = signedUpLearner()
    const skipping = signedUpLearner()

    const offered = await taking.firstTouchesOf(() =>
      new ReadPlacement(taking.dependencies).execute({ playerId: ana }),
    )
    const begun = await taking.firstTouchesOf(() =>
      new BeginPlacement(taking.dependencies).execute({ playerId: ana }),
    )
    assert(begun.answered.ok && begun.answered.value.kind === 'asking')
    const answers = begun.answered.value.items.map(rightAnswerOf)
    const answered = await taking.firstTouchesOf(() =>
      new AnswerPlacement(taking.dependencies).execute({ playerId: ana, band: 1, answers }),
    )
    const skipped = await skipping.firstTouchesOf(() =>
      new SkipPlacement(skipping.dependencies).execute({ playerId: ana }),
    )

    expect(offered.answered).toEqual({ ok: true, value: { kind: 'offered' } })
    assert(answered.answered.ok && answered.answered.value.kind === 'asking')
    expect(answered.answered.value.band).toBe(2)
    expect(skipped.answered).toEqual({ ok: true, value: { kind: 'closed', scores: [] } })
    expect([offered, begun, answered, skipped].map(({ firstTouches }) => firstTouches)).toEqual([
      lockedThenRead,
      lockedThenRead,
      lockedThenRead,
      lockedThenRead,
    ])
  })
})

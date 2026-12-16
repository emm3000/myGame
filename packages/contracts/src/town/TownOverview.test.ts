import { describe, expect, it } from 'vitest'
import { TownOverviewSchema } from '../index'
import { earnedFood, overview, stock, truckTerms, workerTerms } from './TownOverview.testSupport'

const openOrder = {
  hire: 'worker',
  count: 3,
  delivered: 1,
  secondsPerHire: 60,
  startedAt: '2026-11-10T08:55:00.000Z',
  endsAt: '2026-11-10T08:58:00.000Z',
}

const farmLevelThree = {
  level: 3,
  cost: { money: 120, food: 0, power: 0, material: 160 },
  durationSeconds: 300,
  people: 1,
}

const overviewWithFarm = (farm: Record<string, unknown>): Record<string, unknown> => {
  const base = overview()
  return overview({ buildings: { ...(base.buildings as Record<string, unknown>), farm } })
}

const summer = {
  kind: 'summer',
  year: 2,
  endsAt: '2026-11-16T00:00:00.000Z',
  productionPercent: { money: 100, food: 125, power: 100, material: 100 },
  durationPercent: { build: 75, hire: 100 },
}

describe('TownOverviewSchema', () => {
  it('parses a season with its production and duration percents', () => {
    expect(TownOverviewSchema.parse(overview({ season: summer })).season).toEqual(summer)
  })

  it('rejects a season missing the production percent of a resource', () => {
    const { power: _, ...threeResources } = summer.productionPercent

    expect(
      TownOverviewSchema.safeParse(
        overview({ season: { ...summer, productionPercent: threeResources } }),
      ).success,
    ).toBe(false)
  })

  it('rejects a season duration percent of 0', () => {
    const durationPercent = { ...summer.durationPercent, hire: 0 }

    expect(
      TownOverviewSchema.safeParse(overview({ season: { ...summer, durationPercent } })).success,
    ).toBe(false)
  })

  it('parses an open hiring order with its delivered count', () => {
    const hiring = {
      order: openOrder,
      hires: { worker: 1, truck: 0 },
      terms: { worker: workerTerms, truck: truckTerms },
    }

    expect(TownOverviewSchema.parse(overview({ hiring })).hiring).toEqual(hiring)
  })

  it('rejects hires missing a kind', () => {
    const hiring = {
      order: null,
      hires: { worker: 1 },
      terms: { worker: workerTerms, truck: truckTerms },
    }

    expect(TownOverviewSchema.safeParse(overview({ hiring })).success).toBe(false)
  })

  it('rejects a hiring order of no hires', () => {
    const hiring = {
      order: { ...openOrder, count: 0, delivered: 0 },
      hires: { worker: 0, truck: 0 },
      terms: { worker: workerTerms, truck: truckTerms },
    }

    expect(TownOverviewSchema.safeParse(overview({ hiring })).success).toBe(false)
  })

  it('parses the town with the skills earned and its two word counts', () => {
    expect(TownOverviewSchema.parse(overview())).toEqual(overview())
  })

  it('rejects a skill earned on a medieval resource', () => {
    const skills = [{ ...earnedFood, resource: 'gold' }]

    expect(TownOverviewSchema.safeParse(overview({ skills })).success).toBe(false)
  })

  it('parses a next level with the stable words it needs', () => {
    const farm = {
      level: 2,
      nextLevel: { ...farmLevelThree, wordsNeeded: { count: 10, standing: 'stable' } },
    }

    expect(TownOverviewSchema.safeParse(overviewWithFarm(farm)).success).toBe(true)
  })

  it('rejects a next level without its word need', () => {
    const farm = { level: 2, nextLevel: farmLevelThree }

    expect(TownOverviewSchema.safeParse(overviewWithFarm(farm)).success).toBe(false)
  })

  it('rejects a word need of a school path standing', () => {
    const wordsNeeded = { count: 10, standing: 'hold' }
    const farm = { level: 2, nextLevel: { ...farmLevelThree, wordsNeeded } }

    expect(TownOverviewSchema.safeParse(overviewWithFarm(farm)).success).toBe(false)
  })

  it('rejects a word need of no words', () => {
    const wordsNeeded = { count: 0, standing: 'stable' }
    const farm = { level: 2, nextLevel: { ...farmLevelThree, wordsNeeded } }

    expect(TownOverviewSchema.safeParse(overviewWithFarm(farm)).success).toBe(false)
  })

  it("rejects an overview without the town's stable word count", () => {
    const { stableWordCount: _, ...withoutStableWords } = overview()

    expect(TownOverviewSchema.safeParse(withoutStableWords).success).toBe(false)
  })

  it('rejects a fractional count of retained words in the town', () => {
    expect(TownOverviewSchema.safeParse(overview({ retainedWordCount: 1.5 })).success).toBe(false)
  })
})

const learnerFields = {
  lessons: [],
  texts: [],
  bandLines: [],
  lessonSlot: null,
  learning: { retainedWords: null },
  nextStep: { kind: 'lessonToStudy', lessonId: 'lesson-1' },
  chromePhase: 'scaffold',
  scaffold: 'es',
  scaffoldVersion: 3,
  nextDueAt: null,
}

describe('TownOverviewSchema and the learner', () => {
  it.each(Object.entries(learnerFields))('refuses an overview that carries %s', (field, value) => {
    expect(TownOverviewSchema.safeParse(overview({ [field]: value })).error?.issues).toMatchObject([
      { code: 'unrecognized_keys', keys: [field] },
    ])
  })
})

describe('TownOverviewSchema tip', () => {
  it('reads the tip to show', () => {
    expect(TownOverviewSchema.parse(overview({ tip: 'waitingList' })).tip).toBe('waitingList')
  })

  it('refuses a tip the town does not know', () => {
    expect(TownOverviewSchema.safeParse(overview({ tip: 'peasants' })).success).toBe(false)
  })

  it('refuses an overview without its tip', () => {
    const { tip: _, ...withoutTip } = overview()

    expect(TownOverviewSchema.safeParse(withoutTip).success).toBe(false)
  })
})

describe('TownOverviewSchema stock fill instant', () => {
  it('reads the instant a store fills', () => {
    const filling = { ...stock, fullAt: '2026-11-10T19:00:00.000Z' }
    const stocks = { money: stock, food: filling, power: stock, material: stock }

    expect(TownOverviewSchema.parse(overview({ stocks })).stocks.food.fullAt).toBe(filling.fullAt)
  })

  it('refuses a stock without its fill instant', () => {
    const { fullAt: _, ...withoutFullAt } = stock
    const stocks = { money: stock, food: withoutFullAt, power: stock, material: stock }

    expect(TownOverviewSchema.safeParse(overview({ stocks })).success).toBe(false)
  })
})

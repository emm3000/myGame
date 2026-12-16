import { describe, expect, it } from 'vitest'
import { TownContentSchema } from '../index'

const unscaled = { money: 100, food: 100, power: 100, material: 100 }

const productionPercent = {
  spring: unscaled,
  summer: { ...unscaled, food: 125 },
  fall: unscaled,
  winter: { ...unscaled, power: 75 },
}

const durationPercent = {
  spring: { build: 100, hire: 75 },
  summer: { build: 75, hire: 100 },
  fall: { build: 100, hire: 100 },
  winter: { build: 100, hire: 100 },
}

const townContent = (overrides: Record<string, unknown> = {}): unknown => ({
  startingStocks: { money: 400, food: 300, power: 200, material: 500 },
  taxRatePerHour: 12,
  basePeople: 10,
  cityPeople: 200,
  storageBaseCapacity: 1000,
  sitesPerArea: 15,
  terrainBonusPerHour: 5,
  waitingListCap: 4,
  wordNeed: { fromLevel: 3, perLevel: 10, retainedFromLevel: 7 },
  seasons: {
    epoch: '2026-10-05T00:00:00Z',
    daysPerSeason: 7,
    productionPercent,
    durationPercent,
  },
  tips: ['people', 'waitingList'],
  ...overrides,
})

describe('TownContentSchema', () => {
  it('parses the settings with a production percent for fall', () => {
    expect(TownContentSchema.parse(townContent()).seasons.productionPercent.fall).toEqual(unscaled)
  })

  it('refuses a calendar without a percent for fall', () => {
    const { fall: _, ...threeSeasons } = productionPercent
    const seasons = {
      epoch: '2026-10-05T00:00:00Z',
      daysPerSeason: 7,
      productionPercent: threeSeasons,
      durationPercent,
    }

    expect(TownContentSchema.safeParse(townContent({ seasons })).success).toBe(false)
  })

  it('refuses a build percent of 0', () => {
    const seasons = {
      epoch: '2026-10-05T00:00:00Z',
      daysPerSeason: 7,
      productionPercent,
      durationPercent: {
        ...durationPercent,
        winter: { build: 0, hire: 100 },
      },
    }

    expect(TownContentSchema.safeParse(townContent({ seasons })).success).toBe(false)
  })

  it('refuses a season without a hire percent', () => {
    const seasons = {
      epoch: '2026-10-05T00:00:00Z',
      daysPerSeason: 7,
      productionPercent,
      durationPercent: { ...durationPercent, winter: { build: 100 } },
    }

    expect(TownContentSchema.safeParse(townContent({ seasons })).success).toBe(false)
  })

  it('parses the word need curve', () => {
    const parsed = TownContentSchema.parse(townContent())

    expect(parsed.wordNeed).toEqual({ fromLevel: 3, perLevel: 10, retainedFromLevel: 7 })
  })

  it('refuses a word need with a field it does not know', () => {
    const parsed = TownContentSchema.safeParse(
      townContent({ wordNeed: { fromLevel: 3, perLevel: 10, retainedFromLevel: 7, cap: 80 } }),
    )

    expect(parsed.success).toBe(false)
  })

  it('refuses a word need from level 0', () => {
    const parsed = TownContentSchema.safeParse(
      townContent({ wordNeed: { fromLevel: 0, perLevel: 10, retainedFromLevel: 7 } }),
    )

    expect(parsed.success).toBe(false)
  })

  it('refuses an area without sites', () => {
    expect(TownContentSchema.safeParse(townContent({ sitesPerArea: 0 })).success).toBe(false)
  })

  it('refuses a fractional starting stock', () => {
    const startingStocks = { money: 400.5, food: 300, power: 200, material: 500 }

    expect(TownContentSchema.safeParse(townContent({ startingStocks })).success).toBe(false)
  })

  it('refuses settings that list goals', () => {
    const goals = [{ building: 'farm', level: 1 }]

    expect(TownContentSchema.safeParse(townContent({ goals })).success).toBe(false)
  })

  it('parses the tips in their order', () => {
    expect(TownContentSchema.parse(townContent()).tips).toEqual(['people', 'waitingList'])
  })

  it('refuses a tip the town does not know', () => {
    const tips = ['peasants']

    expect(TownContentSchema.safeParse(townContent({ tips })).success).toBe(false)
  })

  it('refuses a tip listed twice', () => {
    const tips = ['people', 'office', 'people']

    expect(TownContentSchema.safeParse(townContent({ tips })).success).toBe(false)
  })
})

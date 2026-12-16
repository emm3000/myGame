import { expect, it } from 'vitest'
import { knownTown } from '../auth/stubApiClient.testSupport'
import { liveTownAt } from './liveTown'
import { townRepaintDelayMsOf } from './townRepaintDelayMsOf'

const finishesAfter = (seconds: number): string =>
  new Date(Date.parse(knownTown.readAt) + seconds * 1000).toISOString()

const townInSeason = (secondsLeft: number) =>
  liveTownAt(
    {
      ...knownTown,
      season: {
        kind: 'summer',
        year: 2,
        endsAt: finishesAfter(secondsLeft),
        productionPercent: { money: 100, food: 125, power: 100, material: 100 },
        durationPercent: { build: 75 },
      },
    },
    0,
  )

it('ignores a countdown already at zero', () => {
  expect(townRepaintDelayMsOf(townInSeason(0))).toBe(60_000)
})

it('repaints once a minute with no countdown running', () => {
  expect(townRepaintDelayMsOf(liveTownAt(knownTown, 0))).toBe(60_000)
})

it("repaints as the season's last minute starts", () => {
  expect(townRepaintDelayMsOf(townInSeason(90))).toBe(30_000)
})

it("repaints every second in the season's last minute", () => {
  expect(townRepaintDelayMsOf(townInSeason(45))).toBe(1000)
})

const materialShortByOne = {
  ...knownTown.stocks,
  material: { ...knownTown.stocks.material, amount: 79 },
}

it("repaints every second in a ready minute's last minute", () => {
  const town = liveTownAt({ ...knownTown, stocks: materialShortByOne }, 15)
  expect(townRepaintDelayMsOf(town)).toBe(1000)
})

it('ignores the ready minute of a card blocked by something other than resources', () => {
  const town = liveTownAt(
    {
      ...knownTown,
      stocks: materialShortByOne,
      people: { ...knownTown.people, free: 1 },
    },
    15,
  )
  expect(townRepaintDelayMsOf(town)).toBe(60_000)
})

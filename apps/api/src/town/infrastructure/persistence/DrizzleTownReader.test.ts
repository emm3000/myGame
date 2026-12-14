import { Instant, MemoryCard, type PlayerId, Town, TownAddress, TownName } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import { afterAll, assert, beforeAll, describe, expect, it } from 'vitest'
import { DrizzleSeenTips } from './DrizzleSeenTips'
import { DrizzleTownReader } from './DrizzleTownReader'
import { DrizzleTownRepository } from './DrizzleTownRepository'
import { townReaderContract } from './townReaderContract.testSupport'
import { townTestDatabase } from './townTestDatabase.testSupport'

const { open, close, pool, registerPlayers, truncateAll } = townTestDatabase()

beforeAll(open)

afterAll(close)

const ana = '00000000-0000-4000-8000-000000000001'

const instantAt = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const anasTown = (playerId: PlayerId): Town => {
  const address = TownAddress.create(1, 1, 1)
  const name = TownName.create('Maple Falls')
  assert(address.ok && name.ok)
  return Town.found({
    id: '00000000-0000-4000-8000-00000000000a',
    playerId,
    name: name.value,
    address: address.value,
    startingStocks: { money: 400, food: 300, power: 200, material: 500 },
    skills: [],
    at: instantAt('2026-11-10T08:00:00Z'),
  })
}

describe('DrizzleTownReader', () => {
  it("reads the town with the player's cards", async () => {
    await truncateAll()
    await registerPlayers([ana])
    const town = anasTown(ana)
    const session = drizzle(pool())
    const towns = new DrizzleTownRepository(session, 'lockFree')
    const reader = new DrizzleTownReader(session)
    const enteredCard = MemoryCard.entered(instantAt('2026-11-10T09:00:00Z'))
    assert((await towns.save(town)).ok)
    await pool().query(
      `INSERT INTO cards (player_id, word_id, state, step, entered_at) VALUES ('${ana}', 'lesson-1-1', 'learning', 0, '2026-11-10T09:00:00Z')`,
    )

    const read = await reader.townWithSchoolOf(ana)

    assert(read.ok && read.value !== undefined)
    expect([read.value.town.id, read.value.cards]).toEqual([
      town.id,
      [{ wordId: 'lesson-1-1', card: enteredCard }],
    ])
  })
})

townReaderContract('DrizzleTownReader', async () => {
  await truncateAll()
  const session = drizzle(pool())
  return {
    reader: new DrizzleTownReader(session),
    towns: new DrizzleTownRepository(session, 'lockFree'),
    seenTips: new DrizzleSeenTips(session),
    registerPlayers,
  }
})

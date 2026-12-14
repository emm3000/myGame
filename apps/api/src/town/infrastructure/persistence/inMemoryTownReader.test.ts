import { Instant } from '@mygame/domain'
import {
  inMemoryAccounts,
  inMemoryCards,
  inMemoryEarnedSkills,
  inMemoryTownReader,
  inMemoryTowns,
  MemorySeenTips,
  MemorySeenTowns,
} from '@mygame/domain/testing'
import { townReaderContract } from './townReaderContract.testSupport'

const signedUpAt = Instant.fromEpochMilliseconds(Date.parse('2026-11-04T08:00:00Z'))

townReaderContract('inMemoryTownReader', async () => {
  const accounts = inMemoryAccounts()
  const towns = inMemoryTowns([], inMemoryEarnedSkills([]))
  const seenTips = new MemorySeenTips()
  return {
    reader: inMemoryTownReader({
      towns,
      cards: inMemoryCards([]),
      seenTips,
      seenTowns: new MemorySeenTowns(towns),
    }),
    towns,
    seenTips,
    registerPlayers: async (playerIds) => {
      for (const id of playerIds) {
        await accounts.addPlayer({
          id,
          email: `${id}@example.com`,
          passwordHash: 'argon2id-hash',
          createdAt: signedUpAt,
          scaffold: 'es',
        })
      }
    },
  }
})

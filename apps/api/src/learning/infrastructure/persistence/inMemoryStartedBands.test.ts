import { inMemoryStartedBands } from '@mygame/domain/testing'
import { startedBandsContract } from './startedBandsContract.testSupport'

startedBandsContract('inMemoryStartedBands', async () => {
  const startedBands = inMemoryStartedBands()
  return {
    startedBands,
    registerPlayers: async () => {},
    startedBandsOf: async (playerId) => startedBands.startedBandsOf(playerId),
  }
})

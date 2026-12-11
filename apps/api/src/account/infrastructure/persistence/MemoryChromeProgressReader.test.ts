import { MemoryChromeProgressReader } from '@mygame/domain/testing'
import { chromeProgressReaderContract } from './chromeProgressReaderContract.testSupport'

chromeProgressReaderContract('MemoryChromeProgressReader', async () => {
  const progress = new MemoryChromeProgressReader()
  return {
    progress,
    signUp: async (playerId) => progress.addPlayer(playerId),
    holdCard: async (playerId, wordId) => progress.holdCard(playerId, wordId),
    retainLesson: async (playerId, lessonId) => progress.retainLesson(playerId, lessonId),
    foundTown: async (playerId) => progress.foundTown(playerId),
    runLesson: async (playerId, lessonId, finishesAt) =>
      progress.runLesson(playerId, lessonId, finishesAt),
  }
})

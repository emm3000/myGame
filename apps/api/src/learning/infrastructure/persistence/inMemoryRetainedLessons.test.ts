import { inMemoryRetainedLessons } from '@mygame/domain/testing'
import { retainedLessonRepositoryContract } from './retainedLessonRepositoryContract.testSupport'

retainedLessonRepositoryContract('inMemoryRetainedLessons', async () => ({
  retainedLessons: inMemoryRetainedLessons([]),
  registerPlayers: async () => {},
}))

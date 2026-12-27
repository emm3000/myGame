import { MemoryCalls } from '@mygame/domain/testing'
import { callsContract } from './callsContract.testSupport'

callsContract('MemoryCalls', async () => ({
  calls: new MemoryCalls(),
  signUp: async () => {},
}))

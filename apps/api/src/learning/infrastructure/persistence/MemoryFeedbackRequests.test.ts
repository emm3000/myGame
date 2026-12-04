import { MemoryFeedbackRequests } from '@mygame/domain/testing'
import { feedbackRequestsContract } from './feedbackRequestsContract.testSupport'

feedbackRequestsContract('MemoryFeedbackRequests', async () => ({
  requests: new MemoryFeedbackRequests(),
  signUp: async () => {},
}))

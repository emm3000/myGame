import type { ApiClient } from '../api/apiClient'
import { knownLearner } from '../auth/stubApiClient.testSupport'
import type { CopyLanguage } from '../copy/playerCopyOf'

export const learnerReadIn =
  (language: CopyLanguage): ApiClient['learner'] =>
  async () => ({ ok: true, value: { ...knownLearner, ...language } })

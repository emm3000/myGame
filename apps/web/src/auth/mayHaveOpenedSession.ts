import type { Player } from '@mygame/contracts'
import type { ApiOutcome } from '../api/apiClient'

export const mayHaveOpenedSession = (outcome: ApiOutcome<Player>): boolean =>
  outcome.ok || outcome.refusal === 'Unexpected'

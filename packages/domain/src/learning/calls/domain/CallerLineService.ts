import type { Result } from '#Result'
import type { ServiceFailure } from '../../feedback/domain/SentenceFeedbackService'
import type { CallerLine } from './CallerLine'
import type { CallTurn } from './CallTurn'

export interface CallerLineService {
  ask(turn: CallTurn): Promise<Result<CallerLine, ServiceFailure>>
}

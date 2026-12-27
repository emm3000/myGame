import type { CallId } from './Call'
import type { CallOffer } from './CallPhrase'

export type AnsweredCall = {
  readonly callId: CallId
  readonly phrases: CallOffer
  readonly firstLine: string
}

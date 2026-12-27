import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import { textFaultOf } from './textFaultOf'

const OWN_SENTENCE_MAX_CHARACTERS = 200

export const refuseOwnSentence = (sentence: string): Result<void, DomainError> => {
  const fault = textFaultOf(sentence, OWN_SENTENCE_MAX_CHARACTERS)
  return fault === undefined ? ok(undefined) : err({ kind: 'OwnSentenceRefused', fault })
}

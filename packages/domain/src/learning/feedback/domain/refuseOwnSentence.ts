import type { DomainError } from '#DomainError'
import { err, ok, type Result } from '#Result'
import type { OwnSentenceFault } from './OwnSentenceFault'

const OWN_SENTENCE_MAX_CHARACTERS = 200

const faultOf = (sentence: string): OwnSentenceFault | undefined => {
  if (sentence.trim() === '') {
    return 'blank'
  }
  if ([...sentence].length > OWN_SENTENCE_MAX_CHARACTERS) {
    return 'tooLong'
  }
  if (!/\p{L}/u.test(sentence)) {
    return 'noLetter'
  }
  return /(?!\p{Script=Latin})\p{L}/u.test(sentence) ? 'notLatin' : undefined
}

export const refuseOwnSentence = (sentence: string): Result<void, DomainError> => {
  const fault = faultOf(sentence)
  return fault === undefined ? ok(undefined) : err({ kind: 'OwnSentenceRefused', fault })
}

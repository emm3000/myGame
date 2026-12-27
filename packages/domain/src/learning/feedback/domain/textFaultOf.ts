import type { OwnSentenceFault } from './OwnSentenceFault'

export const textFaultOf = (text: string, maxCharacters: number): OwnSentenceFault | undefined => {
  if (text.trim() === '') {
    return 'blank'
  }
  if ([...text].length > maxCharacters) {
    return 'tooLong'
  }
  if (!/\p{L}/u.test(text)) {
    return 'noLetter'
  }
  return /(?!\p{Script=Latin})\p{L}/u.test(text) ? 'notLatin' : undefined
}

import { sentenceReadingOf } from '../../feedback/domain/sentenceReadingOf'
import type { StoryUnit } from './Story'

const word = String.raw`[\p{L}\p{M}\p{N}]+(?: ' [\p{L}\p{M}\p{N}]+)?`

const upToThreeWordsBetween = ` (?:${word} ){0,3}`

export const isUnitSaid = ({ forms, allowsWordsBetween }: StoryUnit, said: string): boolean => {
  const reading = ` ${sentenceReadingOf(said).join(' ')} `
  const between = allowsWordsBetween ? upToThreeWordsBetween : ' '
  return forms.some((form) =>
    new RegExp(` ${form.toLowerCase().split(' ').join(between)} `, 'u').test(reading),
  )
}

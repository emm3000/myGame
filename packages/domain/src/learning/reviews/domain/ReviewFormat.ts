import type { MemoryCard } from '#memory/domain/MemoryCard'
import { SKILL_STABILITY_DAYS } from '../../retention/domain/skillStabilityDays'

export type ReviewFormat = 'recognition' | 'recall' | 'sentence'

export const reviewFormatOf = ({ stored }: MemoryCard): ReviewFormat => {
  if (stored.state === 'learning') {
    return 'recognition'
  }
  return stored.state === 'review' && stored.stability >= SKILL_STABILITY_DAYS
    ? 'sentence'
    : 'recall'
}

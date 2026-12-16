import { inMemoryAccounts } from '#account/testing/inMemoryAccounts'
import { inMemoryBandStarts } from '#learning/curriculum/testing/inMemoryBandStarts'
import { inMemoryRetainedLessons } from '#learning/retention/testing/inMemoryRetainedLessons'
import { inMemoryPendingReviews } from '#learning/reviews/testing/inMemoryPendingReviews'
import { inMemoryReviewLog } from '#learning/reviews/testing/inMemoryReviewLog'
import { inMemoryCards } from '#learning/testing/inMemoryCards'
import { inMemoryPlacements } from '#placement/testing/inMemoryPlacements'
import type { TownStores } from '../domain/TownStores'
import { MemorySeenTips } from '../guidance/testing/MemorySeenTips'
import { inMemoryEarnedSkills } from './inMemoryEarnedSkills'
import { type InMemoryTownNews, inMemoryTownNews } from './inMemoryTownNews'
import { inMemoryTownReader } from './inMemoryTownReader'
import { inMemoryTowns } from './inMemoryTowns'
import { MemoryTownNewsReader } from './MemoryTownNewsReader'

export type HeldTownStores = Partial<Omit<TownStores, 'seenTips'>> & {
  readonly seenTips?: MemorySeenTips
}

export const townNewsOver = (news: InMemoryTownNews): TownStores['townNews'] => {
  const reader = new MemoryTownNewsReader((townId) => news.recordedEventsOf(townId))
  return {
    record: (townId, events) => news.record(townId, events),
    newsOf: (townId) => reader.newsOf(townId),
    newsAfter: (townId, after) => reader.newsAfter(townId, after),
  }
}

export const inMemoryTownStores = (held: HeldTownStores): TownStores => {
  const earnedSkills = held.earnedSkills ?? inMemoryEarnedSkills([])
  const towns = held.towns ?? inMemoryTowns([], earnedSkills)
  const cards = held.cards ?? inMemoryCards([])
  const seenTips = held.seenTips ?? new MemorySeenTips()
  return {
    accounts: held.accounts ?? inMemoryAccounts(),
    towns,
    townsWithSchool: held.townsWithSchool ?? inMemoryTownReader({ towns, cards, seenTips }),
    townNews: held.townNews ?? townNewsOver(inMemoryTownNews()),
    cards,
    pendingReviews: held.pendingReviews ?? inMemoryPendingReviews(),
    reviewLog: held.reviewLog ?? inMemoryReviewLog(),
    earnedSkills,
    retainedLessons: held.retainedLessons ?? inMemoryRetainedLessons([]),
    bandStarts: held.bandStarts ?? inMemoryBandStarts([]),
    placements: held.placements ?? inMemoryPlacements([]),
    seenTips,
  }
}

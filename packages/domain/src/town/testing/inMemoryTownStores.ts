import { inMemoryAccounts } from '#account/testing/inMemoryAccounts'
import { inMemoryBandStarts } from '#holdout/testing/inMemoryBandStarts'
import { inMemoryRetainedLessons } from '#learning/retention/testing/inMemoryRetainedLessons'
import { inMemoryPendingReviews } from '#learning/reviews/testing/inMemoryPendingReviews'
import { inMemoryReviewLog } from '#learning/reviews/testing/inMemoryReviewLog'
import { inMemoryCards } from '#learning/testing/inMemoryCards'
import { inMemoryPlacements } from '#placement/testing/inMemoryPlacements'
import { MemorySeenTowns } from '../away/testing/MemorySeenTowns'
import type { TownStores } from '../domain/TownStores'
import { MemorySeenTips } from '../guidance/testing/MemorySeenTips'
import { inMemoryCleanUps } from '../jobs/testing/inMemoryCleanUps'
import { inMemoryRegionMap } from '../jobs/testing/inMemoryRegionMap'
import { inMemoryEarnedSkills } from './inMemoryEarnedSkills'
import { type InMemoryTownNews, inMemoryTownNews } from './inMemoryTownNews'
import { inMemoryTownReader } from './inMemoryTownReader'
import { inMemoryTowns } from './inMemoryTowns'
import { MemoryTownNewsReader } from './MemoryTownNewsReader'

export type HeldTownStores = Partial<Omit<TownStores, 'seenTips' | 'seenTowns'>> & {
  readonly seenTips?: MemorySeenTips
  readonly seenTowns?: MemorySeenTowns
}

export const townNewsOver = (news: InMemoryTownNews): TownStores['townNews'] => {
  const reader = new MemoryTownNewsReader((townId) => news.recordedEventsOf(townId))
  return {
    record: (townId, events) => news.record(townId, events),
    newsOf: (townId) => reader.newsOf(townId),
    newsAfter: (townId, after) => reader.newsAfter(townId, after),
  }
}

type HeldMarks = Required<Pick<HeldTownStores, 'seenTips' | 'seenTowns'>>

const heldMarksOf = (held: HeldTownStores, towns: TownStores['towns']): HeldMarks => ({
  seenTips: held.seenTips ?? new MemorySeenTips(),
  seenTowns: held.seenTowns ?? new MemorySeenTowns(towns),
})

export const inMemoryTownStores = (held: HeldTownStores): TownStores => {
  const accounts = held.accounts ?? inMemoryAccounts()
  const earnedSkills = held.earnedSkills ?? inMemoryEarnedSkills([])
  const towns = held.towns ?? inMemoryTowns([], earnedSkills)
  const cards = held.cards ?? inMemoryCards([])
  const bandStarts = held.bandStarts ?? inMemoryBandStarts([])
  const placements = held.placements ?? inMemoryPlacements([])
  const retainedLessons = held.retainedLessons ?? inMemoryRetainedLessons([])
  const { seenTips, seenTowns } = heldMarksOf(held, towns)
  return {
    accounts,
    towns,
    townsWithSchool:
      held.townsWithSchool ??
      inMemoryTownReader({
        accounts,
        towns,
        cards,
        retainedLessons,
        bandStarts,
        placements,
        seenTips,
        seenTowns,
      }),
    townNews: held.townNews ?? townNewsOver(inMemoryTownNews()),
    cards,
    pendingReviews: held.pendingReviews ?? inMemoryPendingReviews(),
    reviewLog: held.reviewLog ?? inMemoryReviewLog(),
    earnedSkills,
    retainedLessons,
    bandStarts,
    placements,
    regionMap: held.regionMap ?? inMemoryRegionMap([]),
    cleanUps: held.cleanUps ?? inMemoryCleanUps(),
    seenTips,
    seenTowns,
  }
}

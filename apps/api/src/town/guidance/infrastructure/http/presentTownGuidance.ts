import type { TownOverview } from '@mygame/contracts'
import { isoOf } from '#platform/infrastructure/http/isoOf'
import type { GuidanceView } from './gatherGuidanceView'

export const presentTownGuidance = ({
  tip,
  nextDueAt,
}: GuidanceView): Pick<TownOverview, 'tip' | 'nextDueAt'> => ({
  tip,
  nextDueAt: nextDueAt === null ? null : isoOf(nextDueAt),
})

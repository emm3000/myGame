import { eq, type SQL, sql } from 'drizzle-orm'
import { jsonAggregateOf } from '#platform/infrastructure/persistence/jsonAggregateOf'
import { earnedSkills } from './schoolTables'
import { townBuildings, towns, townWaitingWork } from './townTables'

export type AggregatedTown = {
  readonly levels: SQL<unknown>
  readonly waitingWork: SQL<unknown>
  readonly skills: SQL<unknown>
}

export const aggregatedTown: AggregatedTown = {
  levels: jsonAggregateOf(
    townBuildings,
    { building: townBuildings.building, level: townBuildings.level },
    eq(townBuildings.townId, towns.id),
    sql`${townBuildings.building}`,
  ),
  waitingWork: jsonAggregateOf(
    townWaitingWork,
    {
      building: townWaitingWork.building,
      level: townWaitingWork.level,
      costMoney: townWaitingWork.costMoney,
      costFood: townWaitingWork.costFood,
      costPower: townWaitingWork.costPower,
      costMaterial: townWaitingWork.costMaterial,
      durationSeconds: townWaitingWork.durationSeconds,
    },
    eq(townWaitingWork.townId, towns.id),
    sql`${townWaitingWork.position}`,
  ),
  skills: jsonAggregateOf(
    earnedSkills,
    {
      lessonId: earnedSkills.lessonId,
      resource: earnedSkills.resource,
      ratePercent: earnedSkills.ratePercent,
      earnedAt: earnedSkills.earnedAt,
    },
    eq(earnedSkills.playerId, towns.playerId),
    sql`${earnedSkills.earnedAt}, ${earnedSkills.lessonId} COLLATE "C"`,
  ),
}

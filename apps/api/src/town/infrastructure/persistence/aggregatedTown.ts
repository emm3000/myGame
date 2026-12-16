import { eq, type SQL, sql } from 'drizzle-orm'
import { jsonAggregateOf } from '#platform/infrastructure/persistence/jsonAggregateOf'
import { townHires, townHiringOrders } from './hiringTables'
import { earnedSkills } from './schoolTables'
import { townBuildings, towns, townWaitingWork } from './townTables'

export type AggregatedTown = {
  readonly levels: SQL<unknown>
  readonly waitingWork: SQL<unknown>
  readonly hires: SQL<unknown>
  readonly hiringOrder: SQL<unknown>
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
  hires: jsonAggregateOf(
    townHires,
    { hire: townHires.hire, count: townHires.count },
    eq(townHires.townId, towns.id),
    sql`${townHires.hire}`,
  ),
  hiringOrder: jsonAggregateOf(
    townHiringOrders,
    {
      hire: townHiringOrders.hire,
      count: townHiringOrders.count,
      costMoney: townHiringOrders.costMoney,
      costFood: townHiringOrders.costFood,
      costPower: townHiringOrders.costPower,
      costMaterial: townHiringOrders.costMaterial,
      secondsPerHire: townHiringOrders.secondsPerHire,
      startedAt: townHiringOrders.startedAt,
    },
    eq(townHiringOrders.townId, towns.id),
    sql`${townHiringOrders.townId}`,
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

import {
  type BuildingKind,
  Instant,
  type ResourceKind,
  type Stocks,
  type TownEvent,
} from '@mygame/domain'
import { buildingKindOf } from './buildingWorkFromRow'
import type { townEvents } from './newsTables'

type EventRow = typeof townEvents.$inferSelect

type StoredEventKind = EventRow['kind']

type BuildingEventKind = Extract<
  StoredEventKind,
  'building_work_finished' | 'building_work_stopped'
>

type SchoolEventKind = Extract<
  StoredEventKind,
  'lesson_studied' | 'lesson_stopped' | 'skill_earned'
>

const required = <T>(value: T | null, column: string, row: EventRow): T => {
  if (value === null) {
    throw new Error(`Town event ${row.id} of kind ${row.kind} stores no ${column}`)
  }
  return value
}

const amountsFrom = (row: EventRow): Stocks => ({
  money: row.amountMoney,
  food: row.amountFood,
  power: row.amountPower,
  material: row.amountMaterial,
})

const buildingFrom = (row: EventRow): BuildingKind =>
  buildingKindOf[required(row.building, 'building', row)]

const resourceFrom = (row: EventRow): ResourceKind => required(row.resource, 'resource', row)

const buildingEventFromRow = (
  row: EventRow,
  kind: BuildingEventKind,
  occurredAt: Instant,
): TownEvent => {
  switch (kind) {
    case 'building_work_finished':
      return {
        kind: 'buildingWorkFinished',
        building: buildingFrom(row),
        level: required(row.level, 'level', row),
        occurredAt,
      }
    case 'building_work_stopped':
      return {
        kind: 'buildingWorkStopped',
        building: buildingFrom(row),
        level: required(row.level, 'level', row),
        refund: amountsFrom(row),
        occurredAt,
      }
  }
}

const schoolEventFromRow = (
  row: EventRow,
  kind: SchoolEventKind,
  occurredAt: Instant,
): TownEvent => {
  switch (kind) {
    case 'lesson_studied':
      return { kind: 'lessonStudied', lessonId: required(row.lessonId, 'lesson', row), occurredAt }
    case 'lesson_stopped':
      return { kind: 'lessonStopped', lessonId: required(row.lessonId, 'lesson', row), occurredAt }
    case 'skill_earned':
      return {
        kind: 'skillEarned',
        lessonId: required(row.lessonId, 'lesson', row),
        resource: resourceFrom(row),
        ratePercent: required(row.ratePercent, 'rate percent', row),
        occurredAt,
      }
  }
}

export const townEventFromRow = (row: EventRow): TownEvent => {
  const occurredAt = Instant.fromEpochMilliseconds(row.occurredAt.getTime())
  const { kind } = row
  switch (kind) {
    case 'building_work_finished':
    case 'building_work_stopped':
      return buildingEventFromRow(row, kind, occurredAt)
    case 'lesson_studied':
    case 'lesson_stopped':
    case 'skill_earned':
      return schoolEventFromRow(row, kind, occurredAt)
    case 'hiring_delivered':
    case 'hiring_stopped':
    case 'job_back':
    case 'job_called_back':
    case 'clean_up_done':
    case 'clean_up_failed':
      throw new Error(`Town event ${row.id} is of the retired kind ${kind}`)
    case 'became_city':
      return { kind: 'becameCity', occurredAt }
    default: {
      const unreachable: never = kind
      return unreachable
    }
  }
}

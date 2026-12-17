import type { Client } from 'pg'
import { insertRows } from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { busyMayor, idleMayor } from './migrationLearners.testSupport'

export const insertTownOf = async (
  client: Client,
  playerId: string,
  site: number,
  stocks: { readonly money: number; readonly food: number },
): Promise<void> => {
  await client.query(
    `INSERT INTO towns (id, player_id, region, area, site, name, money, food, power, material, stored_at)
     VALUES (gen_random_uuid(), $1, 1, 1, $2, 'Maple Hill', $3, $4, 0, 0, '2026-11-04T08:00:00Z')`,
    [playerId, site, stocks.money, stocks.food],
  )
}

export const plainStocks = { money: 400, food: 300 }

export const busyTown = '00000000-0000-4000-8000-0000000000b1'

export const idleTown = '00000000-0000-4000-8000-0000000000b2'

export const seedTowns = async (client: Client): Promise<void> => {
  const town = { money: 120, food: 50, power: 20, material: 10, stored_at: '2026-12-10T08:00:00Z' }
  await insertRows(client, {
    towns: [
      {
        ...town,
        id: busyTown,
        player_id: busyMayor,
        region: 3,
        area: 4,
        site: 5,
        name: 'Maple Falls',
        full_since_money: '2026-12-11T07:00:00Z',
        full_since_food: '2026-12-11T07:00:00Z',
        full_since_power: '2026-12-11T07:00:00Z',
        full_since_material: '2026-12-11T07:00:00Z',
        work_building: 'office',
        work_level: 2,
        work_started_at: '2026-12-10T08:00:00Z',
        work_finishes_at: '2026-12-10T09:00:00Z',
        work_cost_money: 40,
        work_cost_food: 0,
        work_cost_power: 5,
        work_cost_material: 2,
      },
      {
        ...town,
        id: idleTown,
        player_id: idleMayor,
        region: 1,
        area: 1,
        site: 1,
        name: 'Cedar Hill',
      },
    ],
  })
  await insertRows(client, {
    town_buildings: [
      { town_id: busyTown, building: 'homes', level: 3 },
      { town_id: busyTown, building: 'office', level: 1 },
      { town_id: idleTown, building: 'homes', level: 1 },
    ],
  })
  await insertRows(client, {
    town_waiting_work: [
      {
        town_id: busyTown,
        position: 0,
        building: 'farm',
        level: 2,
        cost_money: 60,
        cost_food: 0,
        cost_power: 0,
        cost_material: 80,
        duration_seconds: 240,
      },
    ],
  })
  await insertRows(client, {
    earned_skills: [
      {
        player_id: busyMayor,
        lesson_id: 'lesson-1',
        resource: 'food',
        rate_percent: 5,
        earned_at: '2026-12-01T09:10:00Z',
      },
    ],
  })
}

export const seedTownNews = async (client: Client): Promise<void> => {
  for (const townId of [busyTown, idleTown]) {
    const event = { town_id: townId, occurred_at: '2026-12-10T08:00:00.123456Z' }
    const hired = { ...event, hire: 'worker', count: 2 }
    const atSite = { ...event, region: 1, area: 2, site: 4 }
    await insertRows(client, {
      town_events: [
        { ...event, kind: 'building_work_finished', building: 'farm', level: 1 },
        { ...event, kind: 'building_work_stopped', building: 'homes', level: 2, amount_money: 45 },
        { ...event, kind: 'lesson_studied', lesson_id: 'lesson-1' },
        { ...event, kind: 'lesson_stopped', lesson_id: 'lesson-2' },
        {
          ...event,
          kind: 'skill_earned',
          lesson_id: 'lesson-1',
          resource: 'food',
          rate_percent: 5,
        },
        { ...event, kind: 'became_city' },
        { ...hired, kind: 'hiring_delivered' },
        { ...hired, kind: 'hiring_stopped', stopped_count: 1, amount_money: 40 },
        { ...atSite, kind: 'job_back', amount_money: 90 },
        { ...atSite, kind: 'job_called_back', amount_money: 30 },
        { ...atSite, kind: 'clean_up_done', amount_money: 40 },
        { ...atSite, kind: 'clean_up_failed' },
      ],
    })
  }
}

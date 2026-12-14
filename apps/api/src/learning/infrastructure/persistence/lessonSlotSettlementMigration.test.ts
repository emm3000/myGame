import { readFileSync } from 'node:fs'
import { Instant, MemoryCard } from '@mygame/domain'
import { drizzle } from 'drizzle-orm/node-postgres'
import type { Client } from 'pg'
import { afterEach, assert, beforeEach, describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import {
  closeWithoutChanges,
  migratedThroughNext,
  openEmptyDatabase,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'
import { DrizzleCardRepository } from './DrizzleCardRepository'

const migrationsBeforeTheFirstSettlement = 51

const migrationsBeforeTheSecondSettlement = 52

const lessonsAtTheSettlements = 70

const instantAt = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const idOf = (number: number): string =>
  `00000000-0000-4000-8000-${number.toString(16).padStart(12, '0')}`

const wordIdsOf = (lessonId: string): ReadonlyArray<string> => {
  const { wordIds }: { readonly wordIds: ReadonlyArray<string> } = JSON.parse(
    readFileSync(apiPackagePath(`content/lessons/${lessonId}.json`), 'utf8'),
  )
  return wordIds
}

const seedSlots = async (
  client: Client,
  slots: ReadonlyArray<{ readonly lessonId: string; readonly finishesAt: string }>,
): Promise<void> => {
  for (const [index, { lessonId, finishesAt }] of slots.entries()) {
    const id = idOf(index + 1)
    await client.query(
      `INSERT INTO players (id, email, password_hash, created_at, report_read_at, scaffold)
       VALUES ($1, $2, 'argon2id-hash', '2026-12-01T08:00:00Z', '2026-12-01T08:00:00Z', 'es')`,
      [id, `learner-${index + 1}@example.com`],
    )
    await client.query(
      `INSERT INTO towns (id, player_id, region, area, site, name, money, food, power, material, stored_at)
       VALUES ($1, $1, 1, $2, 1, 'Maple Falls', 400, 300, 200, 500, '2026-12-01T08:00:00Z')`,
      [id, index + 1],
    )
    await client.query(
      `INSERT INTO town_lesson_slots (town_id, lesson_id, started_at, finishes_at)
       VALUES ($1, $2, '2026-12-12T08:55:00Z', $3)`,
      [id, lessonId, finishesAt],
    )
  }
}

describe.each([
  ['first', migrationsBeforeTheFirstSettlement],
  ['second', migrationsBeforeTheSecondSettlement],
])('the %s settlement of the started lessons', (_, migrationsBeforeTheSettlement) => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  const heldCardsOf = async (playerNumber: number) => {
    const held = await new DrizzleCardRepository(drizzle(client)).cardsOf(idOf(playerNumber))
    assert(held.ok)
    return new Map(held.value.map(({ wordId, card }) => [wordId, card]))
  }

  const entered = (lessonId: string, enteredAt: string) =>
    new Map(
      [...wordIdsOf(lessonId)]
        .sort()
        .map((wordId) => [wordId, MemoryCard.entered(instantAt(enteredAt))]),
    )

  it.each([
    ['finished', '2026-12-12T09:00:00Z'],
    ['running', '2099-12-12T09:00:00Z'],
  ])('enters the cards of a %s lesson at its finish', async (_state, finishesAt) => {
    await migratedThroughNext(client, migrationsBeforeTheSettlement, () =>
      seedSlots(client, [{ lessonId: 'lesson-2', finishesAt }]),
    )

    expect(await heldCardsOf(1)).toEqual(entered('lesson-2', finishesAt))
  })

  it('keeps the cards the player holds and enters only the words without one', async () => {
    const [reviewedWord = '', ...owedWords] = wordIdsOf('lesson-2')

    await migratedThroughNext(client, migrationsBeforeTheSettlement, async () => {
      await seedSlots(client, [{ lessonId: 'lesson-2', finishesAt: '2026-12-12T09:00:00Z' }])
      await client.query(
        `INSERT INTO cards (player_id, word_id, state, step, stability, difficulty, last_review_at, last_rating, entered_at)
         VALUES ($1, $2, 'review', NULL, 10.97, 2.1, '2026-12-08T09:00:00Z', 'good', '2026-12-05T09:00:00Z')`,
        [idOf(1), reviewedWord],
      )
    })

    const held = await heldCardsOf(1)
    expect(held.get(reviewedWord)?.stored).toMatchObject({ state: 'review', stability: 10.97 })
    expect(owedWords.map((wordId) => held.get(wordId))).toEqual(
      owedWords.map(() => MemoryCard.entered(instantAt('2026-12-12T09:00:00Z'))),
    )
  })

  it('enters nothing for a lesson the curriculum does not hold', async () => {
    await migratedThroughNext(client, migrationsBeforeTheSettlement, () =>
      seedSlots(client, [{ lessonId: 'released-1-1', finishesAt: '2026-12-12T09:00:00Z' }]),
    )

    expect(await heldCardsOf(1)).toEqual(new Map())
  })

  it('carries the words of every lesson the curriculum holds', async () => {
    const lessonIds = Array.from(
      { length: lessonsAtTheSettlements },
      (_, index) => `lesson-${index + 1}`,
    )

    await migratedThroughNext(client, migrationsBeforeTheSettlement, () =>
      seedSlots(
        client,
        lessonIds.map((lessonId) => ({ lessonId, finishesAt: '2026-12-12T09:00:00Z' })),
      ),
    )

    const enteredWords: Array<ReadonlyArray<string>> = []
    for (const index of lessonIds.keys()) {
      enteredWords.push([...(await heldCardsOf(index + 1)).keys()])
    }
    expect(enteredWords).toEqual(lessonIds.map((lessonId) => [...wordIdsOf(lessonId)].sort()))
  })
})

describe('the lesson slots after each settlement', () => {
  let client: Client

  beforeEach(async () => {
    client = await openEmptyDatabase()
  })

  afterEach(async () => {
    await closeWithoutChanges(client)
  })

  const seedOneSlotPerKind = () =>
    seedSlots(client, [
      { lessonId: 'lesson-1', finishesAt: '2026-12-12T09:00:00Z' },
      { lessonId: 'released-1-1', finishesAt: '2099-12-12T09:00:00Z' },
    ])

  it('deletes every slot at the first settlement', async () => {
    await migratedThroughNext(client, migrationsBeforeTheFirstSettlement, seedOneSlotPerKind)

    expect((await client.query('SELECT town_id FROM town_lesson_slots')).rows).toEqual([])
  })

  it('drops the table at the second settlement', async () => {
    await migratedThroughNext(client, migrationsBeforeTheSecondSettlement, seedOneSlotPerKind)

    const found = await client.query("SELECT to_regclass('public.town_lesson_slots') AS found")
    expect(found.rows[0].found).toBeNull()
  })
})

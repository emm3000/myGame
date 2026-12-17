import type { Client } from 'pg'
import {
  insertRows,
  type StoredRow,
} from '#platform/infrastructure/persistence/migrationDatabase.testSupport'

export const busyMayor = '00000000-0000-4000-8000-0000000000a1'

export const idleMayor = '00000000-0000-4000-8000-0000000000a2'

export const townlessLearner = '00000000-0000-4000-8000-0000000000a3'

export const learnerTables = [
  'players',
  'sessions',
  'account_tokens',
  'cards',
  'pending_reviews',
  'review_log',
  'band_starts',
  'placements',
  'placement_words',
  'placement_scores',
  'sentence_feedback_requests',
  'retained_lessons',
]

const seedAccounts = async (
  client: Client,
  playerColumnsOfTheVersion: StoredRow,
): Promise<void> => {
  const player = {
    ...playerColumnsOfTheVersion,
    password_hash: 'argon2id-hash',
    created_at: '2026-09-22T08:00:00.123456Z',
  }
  await insertRows(client, {
    players: [
      {
        ...player,
        id: busyMayor,
        email: 'Busy@Example.com',
        scaffold: 'es',
        scaffold_version: 3,
        email_verified_at: '2026-09-22T08:05:00Z',
      },
      { ...player, id: idleMayor, email: 'idle@example.com', scaffold: 'none' },
      { ...player, id: townlessLearner, email: 'townless@example.com', scaffold: 'es' },
    ],
  })
  const expiresAt = '2027-01-22T08:00:00Z'
  await insertRows(client, {
    sessions: [
      { token_digest: 'a'.repeat(64), player_id: busyMayor, expires_at: expiresAt },
      { token_digest: 'b'.repeat(64), player_id: townlessLearner, expires_at: expiresAt },
    ],
  })
  await insertRows(client, {
    account_tokens: [
      {
        token_digest: 'c'.repeat(64),
        player_id: busyMayor,
        kind: 'verify',
        expires_at: expiresAt,
        used_at: '2026-09-22T08:05:00Z',
      },
      {
        token_digest: 'd'.repeat(64),
        player_id: townlessLearner,
        kind: 'reset',
        expires_at: expiresAt,
      },
    ],
  })
}

const seedCards = async (client: Client, playerId: string): Promise<void> => {
  await insertRows(client, {
    cards: [
      {
        player_id: playerId,
        word_id: 'lesson-1-1',
        state: 'review',
        stability: 10.971234567890123,
        difficulty: 2.1043,
        last_review_at: '2026-12-12T09:10:00.123456Z',
        last_rating: 'good',
        entered_at: '2026-12-01T09:00:00Z',
        retained_at: '2026-12-12T09:10:00.123456Z',
      },
      {
        player_id: playerId,
        word_id: 'lesson-1-2',
        state: 'learning',
        step: 0,
        entered_at: '2026-12-01T09:00:00Z',
      },
    ],
  })
  await insertRows(client, {
    pending_reviews: [
      {
        player_id: playerId,
        word_id: 'lesson-1-1',
        hint_shown: true,
        near_miss_answer: 'follow-ups',
        shown_frame: 'I will ___ with you tomorrow.',
        typed_sentence: 'I will follow up with you tomorrow.',
      },
      { player_id: playerId, word_id: 'lesson-1-2', hint_shown: false },
    ],
  })
}

const seedReviewLog = async (client: Client, playerId: string): Promise<void> => {
  const firstReview = {
    player_id: playerId,
    word_id: 'lesson-1-1',
    reviewed_at: '2026-12-01T09:00:00Z',
    format: 'recognition',
    answer: 'follow-up',
    hint_shown: false,
    rating: 'good',
    before_state: 'learning',
    before_step: 0,
    before_entered_at: '2026-12-01T09:00:00Z',
    after_state: 'learning',
    after_step: 1,
    after_stability: 2.3065,
    after_difficulty: 2.1181,
    after_last_review_at: '2026-12-01T09:00:00Z',
    after_last_rating: 'good',
    after_entered_at: '2026-12-01T09:00:00Z',
  }
  const { before_step: _, after_step: __, ...review } = firstReview
  await insertRows(client, {
    review_log: [
      firstReview,
      {
        ...review,
        reviewed_at: '2026-12-12T09:10:00.123456Z',
        format: 'sentence',
        near_miss_answer: 'follow-ups',
        elapsed_days: 11,
        shown_frame: 'I will ___ with you tomorrow.',
        sentence_grade: 'close',
        before_state: 'review',
        before_stability: 2.3065,
        before_difficulty: 2.1181,
        before_last_review_at: '2026-12-01T09:00:00Z',
        before_last_rating: 'good',
        before_retained_at: '2026-12-01T09:00:00Z',
        after_state: 'review',
        after_retained_at: '2026-12-12T09:10:00.123456Z',
      },
    ],
  })
}

const seedPlacement = async (client: Client, playerId: string): Promise<void> => {
  const decidedAt = '2026-11-30T09:00:00Z'
  await insertRows(client, {
    placements: [{ player_id: playerId, kind: 'taken', decided_at: decidedAt }],
  })
  await insertRows(client, {
    placement_words: [
      { player_id: playerId, band: 1, position: 1, word_id: 'lesson-1-2' },
      { player_id: playerId, band: 1, position: 2, word_id: 'lesson-1-1' },
    ],
  })
  await insertRows(client, {
    placement_scores: [{ player_id: playerId, band: 1, score: 27, taken_at: decidedAt }],
  })
  await insertRows(client, {
    band_starts: [
      { player_id: playerId, band: 1, started_at: decidedAt },
      { player_id: playerId, band: 2, started_at: '2026-12-05T09:00:00Z' },
    ],
  })
  await insertRows(client, {
    retained_lessons: [
      { player_id: playerId, lesson_id: 'lesson-1', retained_at: '2026-12-12T09:10:00.123456Z' },
    ],
  })
}

const seedSentenceFeedback = async (client: Client, playerId: string): Promise<void> => {
  const asked = {
    player_id: playerId,
    word_id: 'lesson-1-1',
    sentence: 'I follow up you tomorrow.',
    reading: 'i follow up you tomorrow',
    asked_at: '2026-12-12T09:12:00Z',
  }
  const idOf = (ending: string): string => playerId.slice(0, -4) + ending + playerId.slice(-2)
  await insertRows(client, {
    sentence_feedback_requests: [
      {
        ...asked,
        id: idOf('c1'),
        kind: 'corrected',
        correction: "I'll follow up with you tomorrow.",
        model_id: 'model',
        prompt_id: 'prompt',
        served_model: 'served-model',
        prompt_tokens: 420,
        cached_tokens: 0,
        completion_tokens: 31,
      },
      { ...asked, id: idOf('c2'), failure: 'timeout' },
      { ...asked, id: idOf('c3') },
    ],
  })
}

export const seedLearners = async (
  client: Client,
  playerColumnsOfTheVersion: StoredRow,
): Promise<void> => {
  await seedAccounts(client, playerColumnsOfTheVersion)
  for (const playerId of [busyMayor, idleMayor, townlessLearner]) {
    await seedCards(client, playerId)
    await seedReviewLog(client, playerId)
    await seedPlacement(client, playerId)
    await seedSentenceFeedback(client, playerId)
  }
}

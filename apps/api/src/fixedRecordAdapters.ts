import {
  type Clock,
  type IdGenerator,
  Instant,
  type RandomSource,
  type SessionTokens,
} from '@mygame/domain'

type FixedRecordAdapters = {
  readonly clock: Clock
  readonly ids: IdGenerator
  readonly random: RandomSource
  readonly sessionTokens: SessionTokens
}

const counted = (): (() => number) => {
  let issued = 0
  return () => {
    issued += 1
    return issued
  }
}

export const fixedRecordAdapters = (instant: string): FixedRecordAdapters => {
  const nextId = counted()
  const nextToken = counted()
  return {
    clock: { now: () => Instant.fromEpochMilliseconds(Date.parse(instant)) },
    ids: { newId: () => `00000000-0000-4000-8000-${String(nextId()).padStart(12, '0')}` },
    random: { sampleOf: (items, count) => items.slice(0, count) },
    sessionTokens: { newToken: () => `record-token-${nextToken()}` },
  }
}

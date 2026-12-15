import { describe, expect, it } from 'vitest'
import { Instant } from '#time/Instant'
import type { BandStart } from './BandStart'
import { hasBandStartedAt } from './hasBandStartedAt'

const bandOneStartedAt = Instant.fromEpochMilliseconds(Date.parse('2026-11-23T09:10:00Z'))

const bandOneStart: BandStart = { band: 1, startedAt: bandOneStartedAt }

describe('hasBandStartedAt', () => {
  it('reads false for a player with no band started', () => {
    expect(hasBandStartedAt([], bandOneStartedAt)).toBe(false)
  })

  it('reads true at the instant the first band starts', () => {
    expect(hasBandStartedAt([bandOneStart], bandOneStartedAt)).toBe(true)
  })

  it('reads true long after the first band started', () => {
    const yearLater = Instant.fromEpochMilliseconds(Date.parse('2027-11-23T09:10:00Z'))

    expect(hasBandStartedAt([bandOneStart], yearLater)).toBe(true)
  })

  it('reads false before the stored start of the band', () => {
    const minuteBefore = Instant.fromEpochMilliseconds(Date.parse('2026-11-23T09:09:00Z'))

    expect(hasBandStartedAt([bandOneStart], minuteBefore)).toBe(false)
  })
})

import { type BandStart, type BandStartRepository, Instant, type PlayerId } from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type BandStartRepositoryFixture = {
  readonly starts: BandStartRepository
  readonly registerPlayers: (playerIds: ReadonlyArray<PlayerId>) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

const bandOneStart: BandStart = {
  band: 1,
  startedAt: Instant.fromEpochMilliseconds(Date.parse('2026-12-10T09:00:00Z')),
}

const bandTwoStart: BandStart = {
  band: 2,
  startedAt: Instant.fromEpochMilliseconds(Date.parse('2026-12-11T09:00:00Z')),
}

export const bandStartRepositoryContract = (
  adapterName: string,
  arrange: () => Promise<BandStartRepositoryFixture>,
): void => {
  describe(`${adapterName} as a BandStartRepository`, () => {
    it('answers no start for a player who started no band', async () => {
      const { starts, registerPlayers } = await arrange()
      await registerPlayers([ana])

      expect(await starts.bandStartsOf(ana)).toEqual({ ok: true, value: [] })
    })

    it('reads back each band a player started with its instant, in band order', async () => {
      const { starts, registerPlayers } = await arrange()
      await registerPlayers([ana])

      await starts.save(ana, bandTwoStart)
      await starts.save(ana, bandOneStart)

      expect(await starts.bandStartsOf(ana)).toEqual({
        ok: true,
        value: [bandOneStart, bandTwoStart],
      })
    })

    it('keeps the first instant of a band saved twice', async () => {
      const { starts, registerPlayers } = await arrange()
      await registerPlayers([ana])
      await starts.save(ana, bandOneStart)

      await starts.save(ana, { ...bandOneStart, startedAt: bandTwoStart.startedAt })

      expect(await starts.bandStartsOf(ana)).toEqual({ ok: true, value: [bandOneStart] })
    })

    it('keeps the starts of one player from another', async () => {
      const { starts, registerPlayers } = await arrange()
      await registerPlayers([ana, bruno])

      await starts.save(ana, bandOneStart)

      expect(await starts.bandStartsOf(bruno)).toEqual({ ok: true, value: [] })
    })
  })
}

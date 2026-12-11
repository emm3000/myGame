import { Instant, type PlayerId, type StartedBand, type StartedBands } from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type StartedBandsFixture = {
  readonly startedBands: StartedBands
  readonly registerPlayers: (playerIds: ReadonlyArray<PlayerId>) => Promise<void>
  readonly startedBandsOf: (playerId: PlayerId) => Promise<ReadonlyArray<StartedBand>>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

const bandOneStarted: StartedBand = {
  band: 1,
  startedAt: Instant.fromEpochMilliseconds(Date.parse('2026-12-10T09:00:00Z')),
}

const bandTwoStarted: StartedBand = {
  band: 2,
  startedAt: Instant.fromEpochMilliseconds(Date.parse('2026-12-11T09:00:00Z')),
}

export const startedBandsContract = (
  adapterName: string,
  arrange: () => Promise<StartedBandsFixture>,
): void => {
  describe(`${adapterName} as StartedBands`, () => {
    it('reads back each band a player started in band order', async () => {
      const { startedBands, registerPlayers, startedBandsOf } = await arrange()
      await registerPlayers([ana])

      await startedBands.save(ana, bandTwoStarted)
      await startedBands.save(ana, bandOneStarted)

      expect(await startedBandsOf(ana)).toEqual([bandOneStarted, bandTwoStarted])
    })

    it('keeps the first instant of a band saved twice', async () => {
      const { startedBands, registerPlayers, startedBandsOf } = await arrange()
      await registerPlayers([ana])
      await startedBands.save(ana, bandOneStarted)

      await startedBands.save(ana, { ...bandOneStarted, startedAt: bandTwoStarted.startedAt })

      expect(await startedBandsOf(ana)).toEqual([bandOneStarted])
    })

    it('keeps the started bands of one player from another', async () => {
      const { startedBands, registerPlayers, startedBandsOf } = await arrange()
      await registerPlayers([ana, bruno])

      await startedBands.save(ana, bandOneStarted)

      expect(await startedBandsOf(bruno)).toEqual([])
    })
  })
}

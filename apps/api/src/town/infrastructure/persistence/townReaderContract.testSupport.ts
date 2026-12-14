import {
  Instant,
  type SeenTips,
  Town,
  TownAddress,
  TownName,
  type TownReader,
  type TownRepository,
} from '@mygame/domain'
import { assert, describe, expect, it } from 'vitest'

export type TownReaderArrangement = {
  readonly reader: TownReader
  readonly towns: TownRepository
  readonly seenTips: SeenTips
  readonly registerPlayers: (playerIds: ReadonlyArray<string>) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'

const instantAt = (iso: string): Instant => Instant.fromEpochMilliseconds(Date.parse(iso))

const anasTown = (): Town => {
  const address = TownAddress.create(1, 1, 1)
  const name = TownName.create('Maple Falls')
  assert(address.ok && name.ok)
  return Town.found({
    id: '00000000-0000-4000-8000-00000000000a',
    playerId: ana,
    name: name.value,
    address: address.value,
    startingStocks: { money: 400, food: 300, power: 200, material: 500 },
    skills: [],
    at: instantAt('2026-11-10T08:00:00Z'),
  })
}

export const townReaderContract = (
  adapterName: string,
  arrange: () => Promise<TownReaderArrangement>,
): void => {
  describe(`${adapterName} as a TownReader`, () => {
    it('answers no town for a player who holds none', async () => {
      const { reader, registerPlayers } = await arrange()
      await registerPlayers([ana])

      expect(await reader.townWithSchoolOf(ana)).toEqual({ ok: true, value: undefined })
    })

    it('reads the saved town', async () => {
      const { reader, towns, registerPlayers } = await arrange()
      await registerPlayers([ana])
      const town = anasTown()
      assert((await towns.save(town)).ok)

      const read = await reader.townWithSchoolOf(ana)

      assert(read.ok && read.value !== undefined)
      expect(read.value.town.id).toBe(town.id)
    })

    it('reads no card for a town just founded', async () => {
      const { reader, towns, registerPlayers } = await arrange()
      await registerPlayers([ana])
      assert((await towns.save(anasTown())).ok)

      const read = await reader.townWithSchoolOf(ana)

      expect(read.ok && read.value?.cards).toEqual([])
    })

    it('reads nothing of the learner beside the cards', async () => {
      const { reader, towns, registerPlayers } = await arrange()
      await registerPlayers([ana])
      assert((await towns.save(anasTown())).ok)

      const read = await reader.townWithSchoolOf(ana)

      assert(read.ok && read.value !== undefined)
      expect(Object.keys(read.value).sort()).toEqual(['cards', 'seenAt', 'seenTips', 'town'])
    })

    it('reads the tips the player has seen', async () => {
      const { reader, towns, seenTips, registerPlayers } = await arrange()
      await registerPlayers([ana])
      assert((await towns.save(anasTown())).ok)
      await seenTips.markSeen(ana, 'jobs')

      const read = await reader.townWithSchoolOf(ana)

      expect(read.ok && read.value?.seenTips).toEqual(['jobs'])
    })
  })
}

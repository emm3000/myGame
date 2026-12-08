import { Instant, type PlayerId, type ReportClosings } from '@mygame/domain'
import { describe, expect, it } from 'vitest'

export type ReportClosingsFixture = {
  readonly closings: ReportClosings
  readonly signUp: (playerId: PlayerId, at: Instant) => Promise<void>
}

const ana = '00000000-0000-4000-8000-000000000001'
const bruno = '00000000-0000-4000-8000-000000000002'

const hoursAfterSignUp = (hours: number): Instant =>
  Instant.fromEpochMilliseconds(Date.parse('2026-11-05T08:00:00Z') + hours * 3_600_000)

const signedUpAt = hoursAfterSignUp(0)

export const reportClosingsContract = (
  adapter: string,
  arrange: () => Promise<ReportClosingsFixture>,
): void => {
  describe(`${adapter} as Report closings`, () => {
    it('reads the Report as closed at sign-up', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)

      expect(await closings.closedAt(ana)).toEqual(signedUpAt)
    })

    it('moves the read to the instant of the Report served last', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)
      await closings.serve(ana, hoursAfterSignUp(5))

      await closings.close(ana)

      expect(await closings.closedAt(ana)).toEqual(hoursAfterSignUp(5))
    })

    it('keeps the later Report when an earlier one is served after it', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)
      await closings.serve(ana, hoursAfterSignUp(5))

      await closings.serve(ana, hoursAfterSignUp(3))
      await closings.close(ana)

      expect(await closings.closedAt(ana)).toEqual(hoursAfterSignUp(5))
    })

    it('keeps the read while no Report is served', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)

      await closings.close(ana)

      expect(await closings.closedAt(ana)).toEqual(signedUpAt)
    })

    it('keeps the read until the served Report is closed', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)

      await closings.serve(ana, hoursAfterSignUp(5))

      expect(await closings.closedAt(ana)).toEqual(signedUpAt)
    })

    it('moves the read to the readAt of an earlier Report', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)
      await closings.serve(ana, hoursAfterSignUp(3))
      await closings.serve(ana, hoursAfterSignUp(5))

      await closings.close(ana, hoursAfterSignUp(3))

      expect(await closings.closedAt(ana)).toEqual(hoursAfterSignUp(3))
    })

    it('never closes past the last Report served, whatever readAt says', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)
      await closings.serve(ana, hoursAfterSignUp(5))

      await closings.close(ana, hoursAfterSignUp(8))

      expect(await closings.closedAt(ana)).toEqual(hoursAfterSignUp(5))
    })

    it('closes nothing on a readAt while no Report is served', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)

      await closings.close(ana, hoursAfterSignUp(5))

      expect(await closings.closedAt(ana)).toEqual(signedUpAt)
    })

    it('never moves the close back on an earlier readAt', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)
      await closings.serve(ana, hoursAfterSignUp(5))
      await closings.close(ana)

      await closings.close(ana, hoursAfterSignUp(3))

      expect(await closings.closedAt(ana)).toEqual(hoursAfterSignUp(5))
    })

    it('keeps the close of one player from another', async () => {
      const { closings, signUp } = await arrange()
      await signUp(ana, signedUpAt)
      await signUp(bruno, signedUpAt)
      await closings.serve(ana, hoursAfterSignUp(5))
      await closings.serve(bruno, hoursAfterSignUp(2))

      await closings.close(ana)

      expect(await closings.closedAt(bruno)).toEqual(signedUpAt)
    })

    it('answers no close for an unknown player', async () => {
      const { closings } = await arrange()

      expect(await closings.closedAt(ana)).toBe(undefined)
    })
  })
}

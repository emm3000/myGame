import { defaultMemoryTerms } from '@mygame/domain'
import { type FsrsChain, fsrsCasesEnteredAt, fsrsCasesOf } from '@mygame/domain/testing'
import { assert, describe, expect, it } from 'vitest'
import { fsrsCasesText } from './fsrsCasesText.testSupport'

const doublesOf = ({ steps }: FsrsChain): ReadonlyArray<unknown> =>
  steps.map(({ stability, difficulty, retrievability }) => [stability, difficulty, retrievability])

describe('fsrsCasesText', () => {
  it('names the Node version and the platform that computed the doubles', () => {
    expect(JSON.parse(fsrsCasesText())).toMatchObject({
      node: process.version,
      platform: `${process.platform}-${process.arch}`,
    })
  })

  it('writes every instant of a step in ISO 8601', () => {
    const [first] = JSON.parse(fsrsCasesText()).chains

    expect(first.steps[0]).toEqual({
      rating: 'again',
      reviewedAt: '2022-11-29T12:30:00.000Z',
      state: 'learning',
      step: 0,
      stability: 0.212,
      difficulty: 6.4133,
      dueAt: '2022-11-29T12:31:00.000Z',
      retainedAt: null,
      retrievabilityAt: '2022-11-30T12:31:00.000Z',
      retrievability: expect.closeTo(0.766, 3),
    })
  })

  it('writes doubles that read back to the last bit', () => {
    const built = fsrsCasesOf(defaultMemoryTerms, fsrsCasesEnteredAt)
    assert(built.ok)

    const { chains } = JSON.parse(fsrsCasesText())

    expect(chains.map((chain: FsrsChain) => doublesOf(chain))).toEqual(
      built.value.map((chain) => doublesOf(chain)),
    )
  })

  it('prints the terms each chain was computed with', () => {
    const { chains } = JSON.parse(fsrsCasesText())

    for (const { terms } of chains) {
      expect(terms).toMatchObject({ desiredRetention: 0.9, maximumIntervalDays: 36_500 })
      expect(terms.parameters).toHaveLength(21)
    }
  })

  it('prints the initial difficulty over 10 of the chain computed with it', () => {
    const { chains } = JSON.parse(fsrsCasesText())
    const harderChain = chains.find(
      ({ name }: FsrsChain) => name === 'an initial difficulty over 10',
    )

    expect(harderChain.terms.parameters[4]).toBe(12)
  })
})

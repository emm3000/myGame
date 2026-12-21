import { defaultMemoryTerms, Instant } from '@mygame/domain'
import { fsrsCasesEnteredAt, fsrsCasesOf } from '@mygame/domain/testing'
import { isoOf } from '#platform/infrastructure/http/isoOf'

export const fsrsCasesText = (): string => {
  const chains = fsrsCasesOf(defaultMemoryTerms, fsrsCasesEnteredAt)
  if (!chains.ok) {
    throw new Error(`the FSRS cases stop at ${chains.error.kind}`)
  }
  const cases = {
    node: process.version,
    platform: `${process.platform}-${process.arch}`,
    chains: chains.value,
  }
  const printed = JSON.stringify(
    cases,
    (_, value) => (value instanceof Instant ? isoOf(value) : value),
    2,
  )
  return `${printed}\n`
}

import { cardWordPositionsOf } from './cardWordPositionsOf'
import { frameWordAdmissionsOf } from './frameWordAdmissionsOf'
import type { GateContent } from './GateContent'

export type FrameRuleTerms = {
  readonly admittedAt: ReadonlyMap<string, number>
  readonly taughtAt: ReadonlyMap<string, number>
}

export const frameRuleTermsOf = (
  content: Pick<GateContent, 'curriculum' | 'grammar' | 'lessons'>,
): FrameRuleTerms => ({
  admittedAt: frameWordAdmissionsOf(content),
  taughtAt: cardWordPositionsOf(content),
})

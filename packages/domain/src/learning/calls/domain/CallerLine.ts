import type { CallUsage } from './Call'

export type CallerLine = {
  readonly line: string
  readonly usage: CallUsage
}

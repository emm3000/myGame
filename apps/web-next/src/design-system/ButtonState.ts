import type { Label } from './Label'

export interface HeldReason {
  readonly reason: Label
  readonly ready?: Label | undefined
}

export type OpenState =
  | { readonly kind: 'can' }
  | { readonly kind: 'working'; readonly line: Label }

export type ButtonState =
  | OpenState
  | ({ readonly kind: 'blocked' } & HeldReason)
  | ({ readonly kind: 'marked' } & HeldReason)

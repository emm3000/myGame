import type { NextStep } from '@mygame/contracts'

export type Step<Kind extends NextStep['kind']> = Extract<NextStep, { readonly kind: Kind }>

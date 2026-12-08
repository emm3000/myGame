import { numberBefore } from './android/numberBefore'
import { durations } from './tokens'

export type Declarations = Record<string, string>

const beats = [1, 2, 3]
const staggerMs = numberBefore('ms', durations.stagger)
const peakMs = numberBefore('ms', durations.calm)
const swellMs = peakMs * 2
const waveMs = staggerMs * beats.length + swellMs

function waveShareOf(milliseconds: number): string {
  return `${(milliseconds / waveMs) * 100}%`
}

export function waveKeyframesOf(
  name: string,
  resting: Declarations,
  peaking: Declarations,
): Record<string, Record<string, Declarations>> {
  return {
    [`@keyframes ${name}`]: {
      '0%': resting,
      [waveShareOf(peakMs)]: peaking,
      [waveShareOf(swellMs)]: resting,
      '100%': resting,
    },
  }
}

export function waveAnimationOf(name: string, staggers: number): Declarations {
  return {
    animation: `${name} ${waveMs}ms ease-in-out ${staggers * staggerMs}ms infinite backwards`,
  }
}

export function waveUtilitiesOf(name: string): Record<string, Declarations> {
  return Object.fromEntries(
    beats.map((beat, index) => [`.animate-${name}-${beat}`, waveAnimationOf(name, index)]),
  )
}

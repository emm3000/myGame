import { numberBefore } from './android/numberBefore'
import { durations } from './tokens'

type Declarations = Record<string, string>

const dots = [1, 2, 3]
const staggerMs = numberBefore('ms', durations.stagger)
const peakMs = numberBefore('ms', durations.calm)
const swellMs = peakMs * 2
const waveMs = staggerMs * dots.length + swellMs

const resting: Declarations = { opacity: '0.3', transform: 'translateY(0) scale(1)' }
const peaking: Declarations = { opacity: '1', transform: 'translateY(-3px) scale(1.25)' }

function waveShareOf(milliseconds: number): string {
  return `${(milliseconds / waveMs) * 100}%`
}

export const workingDotKeyframes: Record<string, Record<string, Declarations>> = {
  '@keyframes working-dot': {
    '0%': resting,
    [waveShareOf(peakMs)]: peaking,
    [waveShareOf(swellMs)]: resting,
    '100%': resting,
  },
}

export const workingDotUtilities: Record<string, Declarations> = Object.fromEntries(
  dots.map((dot, index) => [
    `.animate-working-dot-${dot}`,
    {
      animation: `working-dot ${waveMs}ms ease-in-out ${index * staggerMs}ms infinite backwards`,
    },
  ]),
)

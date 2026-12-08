import { type Declarations, waveKeyframesOf, waveUtilitiesOf } from './waveMotion'

const resting: Declarations = { opacity: '0.3', transform: 'translateY(0) scale(1)' }
const peaking: Declarations = { opacity: '1', transform: 'translateY(-3px) scale(1.25)' }

export const workingDotKeyframes: Record<string, Record<string, Declarations>> = waveKeyframesOf(
  'working-dot',
  resting,
  peaking,
)

export const workingDotUtilities: Record<string, Declarations> = waveUtilitiesOf('working-dot')

import { type Declarations, waveKeyframesOf, waveUtilitiesOf } from './waveMotion'

const resting: Declarations = { y: '9px', height: '6px' }
const peaking: Declarations = { y: '4px', height: '16px' }

export const soundingBarKeyframes: Record<string, Record<string, Declarations>> = waveKeyframesOf(
  'sounding-bar',
  resting,
  peaking,
)

export const soundingBarUtilities: Record<string, Declarations> = waveUtilitiesOf('sounding-bar')

import { type Declarations, waveAnimationOf, waveKeyframesOf } from './waveMotion'

const resting: Declarations = { r: '5px' }
const peaking: Declarations = { r: '6.25px' }

export const recordingCircleKeyframes: Record<
  string,
  Record<string, Declarations>
> = waveKeyframesOf('recording-circle', resting, peaking)

export const recordingCircleUtilities: Record<string, Declarations> = {
  '.animate-recording-circle': waveAnimationOf('recording-circle', 0),
}

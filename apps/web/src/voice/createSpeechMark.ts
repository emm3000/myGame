import { createSoundingSwitch } from './createSoundingSwitch'
import type { Sounding } from './Sounding'

const lostEndCheckMilliseconds = 500

const longestLineMilliseconds = 15_000

export interface SpeechMark {
  readonly sounding: Sounding
  readonly turnOn: () => void
  readonly turnOff: () => void
}

export function createSpeechMark(synthesis: SpeechSynthesis | undefined): SpeechMark {
  const { sounding, turn } = createSoundingSwitch()
  let lostEndCheck: ReturnType<typeof setInterval> | undefined
  let limit: ReturnType<typeof setTimeout> | undefined
  const stopWatching = (): void => {
    clearInterval(lostEndCheck)
    clearTimeout(limit)
  }
  const turnOff = (): void => {
    stopWatching()
    turn(false)
  }
  const turnOffOnceSilent = (): void => {
    if (synthesis?.speaking || synthesis?.pending) {
      return
    }
    turnOff()
  }
  const cutOff = (): void => {
    synthesis?.cancel()
    turnOff()
  }
  return {
    sounding,
    turnOn: () => {
      stopWatching()
      lostEndCheck = setInterval(turnOffOnceSilent, lostEndCheckMilliseconds)
      limit = setTimeout(cutOff, longestLineMilliseconds)
      turn(true)
    },
    turnOff,
  }
}

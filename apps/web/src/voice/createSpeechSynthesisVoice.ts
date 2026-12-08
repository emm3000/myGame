import type { BrowserVoice } from './BrowserVoice'
import { createSpeechMark } from './createSpeechMark'

const usEnglish = 'en-US'

const macosPlainVoiceName = 'Samantha'

const learnerSpeechRate = 0.8

const localUsEnglishVoiceOf = (
  voices: ReadonlyArray<SpeechSynthesisVoice>,
): SpeechSynthesisVoice | undefined => {
  const allowed = voices.filter(({ lang, localService }) => lang === usEnglish && localService)
  return (
    allowed.find((voice) => voice.default) ??
    allowed.find(({ name }) => name === macosPlainVoiceName) ??
    allowed[0]
  )
}

const utteranceOf = (line: string, voice: SpeechSynthesisVoice): SpeechSynthesisUtterance => {
  const utterance = new SpeechSynthesisUtterance(line)
  utterance.voice = voice
  utterance.lang = voice.lang
  utterance.rate = learnerSpeechRate
  return utterance
}

export function createSpeechSynthesisVoice(): BrowserVoice {
  const synthesis: SpeechSynthesis | undefined = globalThis.speechSynthesis
  const mark = createSpeechMark(synthesis)
  let asked: ReadonlyArray<SpeechSynthesisUtterance> = []
  const chosenVoice = (): SpeechSynthesisVoice | undefined =>
    localUsEnglishVoiceOf(synthesis?.getVoices() ?? [])
  const stop = (): void => {
    asked = []
    synthesis?.cancel()
    mark.turnOff()
  }
  const speak = (utterance: SpeechSynthesisUtterance): void => {
    const whileAsked = (change: () => void) => (): void => {
      if (asked.includes(utterance)) {
        change()
      }
    }
    utterance.addEventListener('start', whileAsked(mark.turnOn))
    utterance.addEventListener('error', whileAsked(mark.turnOff))
    if (utterance === asked.at(-1)) {
      utterance.addEventListener('end', whileAsked(mark.turnOff))
    }
    synthesis?.speak(utterance)
  }
  return {
    canSpeak: () => chosenVoice() !== undefined,
    onVoicesChanged: (listener) => {
      synthesis?.addEventListener('voiceschanged', listener)
      return () => synthesis?.removeEventListener('voiceschanged', listener)
    },
    say: (lines) => {
      const voice = chosenVoice()
      if (voice === undefined) {
        return
      }
      stop()
      asked = lines.map((line) => utteranceOf(line, voice))
      for (const utterance of asked) {
        speak(utterance)
      }
    },
    stop,
    sounding: mark.sounding,
  }
}

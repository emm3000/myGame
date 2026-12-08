import type { BrowserVoice } from './BrowserVoice'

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
  const chosenVoice = (): SpeechSynthesisVoice | undefined =>
    localUsEnglishVoiceOf(synthesis?.getVoices() ?? [])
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
      synthesis?.cancel()
      for (const line of lines) {
        synthesis?.speak(utteranceOf(line, voice))
      }
    },
    stop: () => synthesis?.cancel(),
  }
}

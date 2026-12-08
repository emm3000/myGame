import { useEffect, useState } from 'react'
import type { RecordAnswer } from '../voice/BrowserRecorder'
import { useBrowserRecorder } from '../voice/useBrowserRecorder'
import { useBrowserVoice } from '../voice/useBrowserVoice'
import { useSounding } from '../voice/useSounding'

type TakeStanding = 'ready' | 'recording' | 'unreachable'

export interface WordTakeHandle {
  readonly standing: TakeStanding
  readonly record: () => Promise<void>
  readonly stop: () => void
  readonly play: (() => void) | undefined
  readonly isPlaying: boolean
  readonly stopPlaying: () => void
}

export function useWordTake(frame: string, onDenied: () => void): WordTakeHandle {
  const recorder = useBrowserRecorder()
  const voice = useBrowserVoice()
  const isPlaying = useSounding(recorder.sounding)
  const [standing, setStanding] = useState<TakeStanding>('ready')
  const [take, setTake] = useState<Blob>()
  useEffect(() => {
    recorder.readTake(frame).then((kept) => setTake((made) => made ?? kept))
    return () => {
      recorder.stop()
      recorder.stopPlaying()
    }
  }, [recorder, frame])
  const endTake = (made: Blob | undefined): void => {
    setStanding('ready')
    setTake((earlier) => made ?? earlier)
  }
  const draw = (answer: RecordAnswer): void => {
    if (answer === 'denied') {
      onDenied()
    }
    if (answer === 'recording' || answer === 'unreachable') {
      setStanding(answer)
    }
  }
  const playTake = (made: Blob): void => {
    voice.stop()
    recorder.play(made)
  }
  return {
    standing,
    record: async () => {
      voice.stop()
      recorder.stopPlaying()
      draw(await recorder.record(frame, endTake))
    },
    stop: recorder.stop,
    play: take === undefined || standing === 'recording' ? undefined : () => playTake(take),
    isPlaying,
    stopPlaying: recorder.stopPlaying,
  }
}

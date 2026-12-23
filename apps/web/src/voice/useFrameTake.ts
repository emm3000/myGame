import { useEffect, useState } from 'react'
import type { RecordAnswer } from './BrowserRecorder'
import { useBrowserRecorder } from './useBrowserRecorder'
import { useBrowserVoice } from './useBrowserVoice'
import { useSounding } from './useSounding'

type TakeStanding = 'ready' | 'recording' | 'unreachable'

export interface FrameTakeHandle {
  readonly standing: TakeStanding
  readonly record: () => Promise<void>
  readonly stop: () => void
  readonly play: (() => void) | undefined
  readonly isPlaying: boolean
  readonly stopPlaying: () => void
}

export function useFrameTake(frame: string, onDenied: () => void): FrameTakeHandle {
  const recorder = useBrowserRecorder()
  const voice = useBrowserVoice()
  const isPlaying = useSounding(recorder.sounding)
  const [standing, setStanding] = useState<TakeStanding>('ready')
  const [take, setTake] = useState<Blob>()
  useEffect(() => recorder.onTakesDeleted(() => setTake(undefined)), [recorder])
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
    if (standing === 'recording') {
      recorder.stopThenPlay(made)
      return
    }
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
    play: take === undefined ? undefined : () => playTake(take),
    isPlaying,
    stopPlaying: recorder.stopPlaying,
  }
}

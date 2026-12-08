import { useEffect, useState } from 'react'
import type { RecordAnswer } from '../voice/BrowserRecorder'
import { useBrowserRecorder } from '../voice/useBrowserRecorder'
import { useBrowserVoice } from '../voice/useBrowserVoice'

type TakeStanding = 'ready' | 'recording' | 'unreachable'

export interface WordTakeHandle {
  readonly standing: TakeStanding
  readonly record: () => Promise<void>
  readonly stop: () => void
  readonly play: (() => void) | undefined
}

export function useWordTake(frame: string, onDenied: () => void): WordTakeHandle {
  const recorder = useBrowserRecorder()
  const voice = useBrowserVoice()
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
  return {
    standing,
    record: async () => {
      voice.stop()
      draw(await recorder.record(frame, endTake))
    },
    stop: recorder.stop,
    play: take === undefined || standing === 'recording' ? undefined : () => recorder.play(take),
  }
}

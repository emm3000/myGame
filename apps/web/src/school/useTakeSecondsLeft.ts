import { useEffect, useState } from 'react'
import { elapsedMsSince } from '../time/elapsedMsSince'
import { longestTakeMilliseconds } from '../voice/longestTakeMilliseconds'

const longestTakeSeconds = longestTakeMilliseconds / 1000

const repaintMs = 250

const secondsLeftAt = (elapsedMs: number): number =>
  Math.ceil(Math.max(0, longestTakeMilliseconds - elapsedMs) / 1000)

export function useTakeSecondsLeft(isRecording: boolean): number {
  const [secondsLeft, setSecondsLeft] = useState(longestTakeSeconds)
  useEffect(() => {
    if (!isRecording) {
      return
    }
    const startedAtMs = Date.now()
    const repaint = setInterval(
      () => setSecondsLeft(secondsLeftAt(elapsedMsSince(startedAtMs, Date.now()))),
      repaintMs,
    )
    return () => {
      clearInterval(repaint)
      setSecondsLeft(longestTakeSeconds)
    }
  }, [isRecording])
  return secondsLeft
}

import { type ReactElement, useEffect } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { LabelText } from '../design-system/LabelText'
import { SoundLabel } from '../design-system/SoundLabel'
import { useBrowserRecorder } from './useBrowserRecorder'
import { useBrowserVoice } from './useBrowserVoice'

export function ListenButton({
  spokenLines,
}: {
  readonly spokenLines: ReadonlyArray<string>
}): ReactElement {
  const { canSpeak, isSounding, say, stop } = useBrowserVoice()
  const { stopPlaying, stopThen } = useBrowserRecorder()
  useEffect(() => stop, [stop])
  const { fixedCopy } = usePlayerCopy()
  const state: ButtonState = canSpeak
    ? { kind: 'can' }
    : {
        kind: 'blocked',
        reason: fixedCopy((catalog) => catalog.lessonsLessonWordListenBlocked()),
      }
  const listenLabel = fixedCopy((catalog) => catalog.lessonsLessonWordListen())
  const listen = (): void => {
    stopPlaying()
    stopThen(() => say(spokenLines))
  }
  return (
    <Button type="button" tone="outlined" state={state} onClick={isSounding ? stop : listen}>
      {canSpeak ? (
        <SoundLabel
          quiet={listenLabel}
          sounding={fixedCopy((catalog) => catalog.lessonsLessonWordRecordStop())}
          isSounding={isSounding}
        />
      ) : (
        <LabelText label={listenLabel} />
      )}
    </Button>
  )
}

import { type ReactElement, useEffect } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { LabelText } from '../design-system/LabelText'
import { SoundLabel } from '../design-system/SoundLabel'
import { useBrowserRecorder } from '../voice/useBrowserRecorder'
import { useBrowserVoice } from '../voice/useBrowserVoice'
import type { LessonWord } from './lessonWordsOf'

function FrameListenButton({ word }: { readonly word: LessonWord }): ReactElement {
  const { canSpeak, isSounding, say, stop } = useBrowserVoice()
  const { stopPlaying, stopThen } = useBrowserRecorder()
  useEffect(() => stop, [stop])
  const { fixedCopy } = usePlayerCopy()
  const state: ButtonState = canSpeak
    ? { kind: 'can' }
    : {
        kind: 'blocked',
        reason: fixedCopy((catalog) => catalog.schoolLessonWordListenBlocked()),
      }
  const listenLabel = fixedCopy((catalog) => catalog.schoolLessonWordListen())
  const listen = (): void => {
    stopPlaying()
    stopThen(() => say([word.word, word.frame]))
  }
  return (
    <Button type="button" tone="outlined" state={state} onClick={isSounding ? stop : listen}>
      {canSpeak ? (
        <SoundLabel
          quiet={listenLabel}
          sounding={fixedCopy((catalog) => catalog.schoolLessonWordRecordStop())}
          isSounding={isSounding}
        />
      ) : (
        <LabelText label={listenLabel} />
      )}
    </Button>
  )
}

export function ListenButton({ word }: { readonly word: LessonWord }): ReactElement {
  return <FrameListenButton key={word.frame} word={word} />
}

import { type ReactElement, useEffect } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { LabelText } from '../design-system/LabelText'
import { useBrowserVoice } from '../voice/useBrowserVoice'
import type { LessonWord } from './lessonWordsOf'

function FrameListenButton({ word }: { readonly word: LessonWord }): ReactElement {
  const { canSpeak, say, stop } = useBrowserVoice()
  useEffect(() => stop, [stop])
  const { fixedCopy } = usePlayerCopy()
  const state: ButtonState = canSpeak
    ? { kind: 'can' }
    : {
        kind: 'blocked',
        reason: fixedCopy((catalog) => catalog.schoolLessonWordListenBlocked()),
      }
  return (
    <Button
      type="button"
      tone="outlined"
      state={state}
      onClick={() => say([word.word, word.frame])}
    >
      <LabelText label={fixedCopy((catalog) => catalog.schoolLessonWordListen())} />
    </Button>
  )
}

export function ListenButton({ word }: { readonly word: LessonWord }): ReactElement {
  return <FrameListenButton key={word.frame} word={word} />
}

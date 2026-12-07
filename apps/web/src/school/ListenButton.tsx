import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { LabelText } from '../design-system/LabelText'
import { useBrowserVoice } from '../voice/useBrowserVoice'
import type { LessonWord } from './lessonWordsOf'

export function ListenButton({ word }: { readonly word: LessonWord }): ReactElement {
  const { canSpeak, say } = useBrowserVoice()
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

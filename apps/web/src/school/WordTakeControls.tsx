import { type ReactElement, useState } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { LabelText } from '../design-system/LabelText'
import { useWordTake } from './useWordTake'

interface FrameTakeControlsProps {
  readonly frame: string
  readonly isDenied: boolean
  readonly onDenied: () => void
}

function FrameTakeControls({ frame, isDenied, onDenied }: FrameTakeControlsProps): ReactElement {
  const { standing, record, stop, play } = useWordTake(frame, onDenied)
  const { fixedCopy } = usePlayerCopy()
  const isRecording = standing === 'recording'
  const recordState = (): ButtonState => {
    if (isDenied) {
      const reason = fixedCopy((catalog) => catalog.schoolLessonWordRecordDenied())
      return { kind: 'blocked', reason }
    }
    if (standing === 'unreachable') {
      const reason = fixedCopy((catalog) => catalog.schoolLessonWordRecordUnreachable())
      return { kind: 'marked', reason }
    }
    return { kind: 'can' }
  }
  return (
    <>
      <Button
        type="button"
        tone="outlined"
        state={recordState()}
        announcesReason
        onClick={isRecording ? stop : record}
      >
        <LabelText
          label={fixedCopy((catalog) =>
            isRecording ? catalog.schoolLessonWordRecordStop() : catalog.schoolLessonWordRecord(),
          )}
        />
      </Button>
      {play !== undefined && (
        <Button type="button" tone="outlined" onClick={play}>
          <LabelText label={fixedCopy((catalog) => catalog.schoolLessonWordTakePlay())} />
        </Button>
      )}
    </>
  )
}

export function WordTakeControls({ frame }: { readonly frame: string }): ReactElement {
  const [isDenied, setDenied] = useState(false)
  return (
    <FrameTakeControls
      key={frame}
      frame={frame}
      isDenied={isDenied}
      onDenied={() => setDenied(true)}
    />
  )
}

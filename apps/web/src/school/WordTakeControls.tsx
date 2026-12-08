import { type ReactElement, useState } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { formatDuration } from '../design-system/formatDuration'
import type { Label } from '../design-system/Label'
import { LiveRegion } from '../design-system/LiveRegion'
import { RecordingLabel } from '../design-system/RecordingLabel'
import { SoundLabel } from '../design-system/SoundLabel'
import { useTakeSecondsLeft } from './useTakeSecondsLeft'
import { useWordTake } from './useWordTake'

interface FrameTakeControlsProps {
  readonly frame: string
  readonly denied: Label | undefined
  readonly onDenied: () => void
}

function FrameTakeControls({ frame, denied, onDenied }: FrameTakeControlsProps): ReactElement {
  const { standing, record, stop, play, isPlaying, stopPlaying } = useWordTake(frame, onDenied)
  const { fixedCopy } = usePlayerCopy()
  const isRecording = standing === 'recording'
  const secondsLeft = useTakeSecondsLeft(isRecording)
  const recordState = (): ButtonState => {
    if (denied !== undefined) {
      return { kind: 'blocked', reason: denied }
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
        <RecordingLabel
          quiet={fixedCopy((catalog) => catalog.schoolLessonWordRecord())}
          recording={fixedCopy((catalog) => catalog.schoolLessonWordRecordStop())}
          isRecording={isRecording}
          timeLeft={formatDuration(secondsLeft)}
        />
      </Button>
      {play !== undefined && (
        <Button type="button" tone="outlined" onClick={isPlaying ? stopPlaying : play}>
          <SoundLabel
            quiet={fixedCopy((catalog) => catalog.schoolLessonWordTakePlay())}
            sounding={fixedCopy((catalog) => catalog.schoolLessonWordRecordStop())}
            isSounding={isPlaying}
          />
        </Button>
      )}
    </>
  )
}

export function WordTakeControls({ frame }: { readonly frame: string }): ReactElement {
  const [isDenied, setDenied] = useState(false)
  const { fixedCopy } = usePlayerCopy()
  const denied = isDenied
    ? fixedCopy((catalog) => catalog.schoolLessonWordRecordDenied())
    : undefined
  return (
    <>
      <FrameTakeControls
        key={frame}
        frame={frame}
        denied={denied}
        onDenied={() => setDenied(true)}
      />
      <LiveRegion labels={denied === undefined ? [] : [denied]} sequence={0} />
    </>
  )
}

import { type ReactElement, useState } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { formatDuration } from '../design-system/formatDuration'
import { LiveRegion } from '../design-system/LiveRegion'
import { RecordingLabel } from '../design-system/RecordingLabel'
import { SoundLabel } from '../design-system/SoundLabel'
import { spokenLanguageOf } from '../design-system/spokenLanguageOf'
import { spokenLineOf } from '../design-system/spokenLineOf'
import { useTakeSecondsLeft } from './useTakeSecondsLeft'
import { useWordTake } from './useWordTake'

interface FrameTakeControlsProps {
  readonly frame: string
  readonly isDenied: boolean
  readonly onDenied: () => void
}

function FrameTakeControls({ frame, isDenied, onDenied }: FrameTakeControlsProps): ReactElement {
  const { standing, record, stop, play, isPlaying, stopPlaying } = useWordTake(frame, onDenied)
  const { fixedCopy } = usePlayerCopy()
  const isRecording = standing === 'recording'
  const secondsLeft = useTakeSecondsLeft(isRecording)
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
  const denied = fixedCopy((catalog) => catalog.schoolLessonWordRecordDenied())
  return (
    <>
      <FrameTakeControls
        key={frame}
        frame={frame}
        isDenied={isDenied}
        onDenied={() => setDenied(true)}
      />
      <div lang={spokenLanguageOf(denied)} className="contents">
        <LiveRegion line={isDenied ? spokenLineOf(denied) : ''} sequence={0} />
      </div>
    </>
  )
}

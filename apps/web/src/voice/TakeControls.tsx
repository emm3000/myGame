import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import type { ButtonState } from '../design-system/ButtonState'
import { formatDuration } from '../design-system/formatDuration'
import { RecordingLabel } from '../design-system/RecordingLabel'
import { SoundLabel } from '../design-system/SoundLabel'
import { useFrameTake } from './useFrameTake'
import type { MicrophoneDenial } from './useMicrophoneDenial'
import { type ReportPlayOffer, usePlayOfferReport } from './usePlayOfferReport'
import { useTakeSecondsLeft } from './useTakeSecondsLeft'

export interface TakeControlsProps {
  readonly frame: string
  readonly denial: MicrophoneDenial
  readonly onPlayOffer?: ReportPlayOffer | undefined
}

export function TakeControls({ frame, denial, onPlayOffer }: TakeControlsProps): ReactElement {
  const { standing, record, stop, play, isPlaying, stopPlaying } = useFrameTake(frame, denial.deny)
  const { fixedCopy } = usePlayerCopy()
  usePlayOfferReport(play !== undefined, onPlayOffer)
  const isRecording = standing === 'recording'
  const secondsLeft = useTakeSecondsLeft(isRecording)
  const recordState = (): ButtonState => {
    if (denial.reason !== undefined) {
      return { kind: 'blocked', reason: denial.reason }
    }
    if (standing === 'unreachable') {
      const reason = fixedCopy((catalog) => catalog.lessonsLessonWordRecordUnreachable())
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
          quiet={fixedCopy((catalog) => catalog.lessonsLessonWordRecord())}
          recording={fixedCopy((catalog) => catalog.lessonsLessonWordRecordStop())}
          isRecording={isRecording}
          timeLeft={formatDuration(secondsLeft)}
        />
      </Button>
      {play !== undefined && (
        <Button type="button" tone="outlined" onClick={isPlaying ? stopPlaying : play}>
          <SoundLabel
            quiet={fixedCopy((catalog) => catalog.lessonsLessonWordTakePlay())}
            sounding={fixedCopy((catalog) => catalog.lessonsLessonWordRecordStop())}
            isSounding={isPlaying}
          />
        </Button>
      )}
    </>
  )
}

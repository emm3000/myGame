import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { LabelText } from '../design-system/LabelText'
import type { MicrophoneDenial } from '../voice/useMicrophoneDenial'
import type { ReportPlayOffer } from '../voice/usePlayOfferReport'
import { VoiceControls } from '../voice/VoiceControls'

export interface SentenceVoiceProps {
  readonly text: string
  readonly isOpen: boolean
  readonly denial: MicrophoneDenial
  readonly onSay: () => void
  readonly onPlayOffer: ReportPlayOffer
}

export function SentenceVoice({
  text,
  isOpen,
  denial,
  onSay,
  onPlayOffer,
}: SentenceVoiceProps): ReactElement {
  const controlsId = useId()
  const { fixedCopy } = usePlayerCopy()
  return (
    <>
      <div className="-ml-1">
        <Button
          type="button"
          tone="link"
          isExpanded={isOpen}
          controls={isOpen ? controlsId : undefined}
          onClick={onSay}
        >
          <span className="grow text-left">
            <LabelText label={fixedCopy((catalog) => catalog.todaySentenceSay())} />
          </span>
        </Button>
      </div>
      {isOpen && (
        <div id={controlsId} className="flex flex-col gap-3 pb-3">
          <VoiceControls
            frame={text}
            spokenLines={[text]}
            denial={denial}
            onPlayOffer={onPlayOffer}
          />
        </div>
      )}
    </>
  )
}

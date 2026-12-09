import type { ReactElement } from 'react'
import { Panel } from '../design-system/Panel'
import {
  ReadingSentences,
  type ReadingSentencesProps,
  type SentenceFoot,
} from '../design-system/ReadingSentences'
import { frameTextOf } from '../review/frameTextOf'
import { MicrophoneDenialRegion } from './MicrophoneDenialRegion'
import { SentenceVoice } from './SentenceVoice'
import { useMicrophoneDenial } from './useMicrophoneDenial'
import { useOpenSentence } from './useOpenSentence'

export interface VoicedSentencesProps {
  readonly sentences: ReadingSentencesProps['sentences']
  readonly labelledBy?: string
}

export function VoicedSentences({ sentences, labelledBy }: VoicedSentencesProps): ReactElement {
  const texts = sentences.map((sentence) => frameTextOf(sentence))
  const denial = useMicrophoneDenial()
  const open = useOpenSentence(texts, denial.reason !== undefined)
  const voiceUnder = (text: string): SentenceFoot => {
    const isOpen = text === open.text
    return {
      content: (
        <SentenceVoice
          text={text}
          isOpen={isOpen}
          denial={denial}
          onSay={() => open.toggle(text)}
          onPlayOffer={(isOffered) => open.offerPlay(text, isOffered)}
        />
      ),
      sentenceRef: isOpen ? open.ref : undefined,
    }
  }
  return (
    <Panel
      element="section"
      toneClass="bg-surface-sunken font-sans text-ink"
      spacingClass="gap-3 p-4"
      labelledBy={labelledBy}
    >
      <ReadingSentences
        key={texts.join(' ')}
        sentences={sentences}
        footOf={(sentence) => voiceUnder(frameTextOf(sentence))}
      />
      <MicrophoneDenialRegion denial={denial} />
    </Panel>
  )
}

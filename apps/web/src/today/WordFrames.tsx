import type { KeepGoingWord } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { Panel } from '../design-system/Panel'
import { ReadingSentences, type SentenceFoot } from '../design-system/ReadingSentences'
import { frameTextOf } from '../review/frameTextOf'
import { MicrophoneDenialRegion } from '../voice/MicrophoneDenialRegion'
import { useMicrophoneDenial } from '../voice/useMicrophoneDenial'
import { SentenceVoice } from './SentenceVoice'
import { useOpenSentence } from './useOpenSentence'

export interface WordFramesProps {
  readonly words: ReadonlyArray<KeepGoingWord>
}

export function WordFrames({ words }: WordFramesProps): ReactElement {
  const sentences = words.flatMap(({ frames }) => frames)
  const texts = sentences.map((frame) => frameTextOf(frame))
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
    >
      <ReadingSentences
        key={texts.join(' ')}
        sentences={sentences}
        ground="sunken"
        footOf={(sentence) => voiceUnder(frameTextOf(sentence))}
      />
      <MicrophoneDenialRegion denial={denial} />
    </Panel>
  )
}

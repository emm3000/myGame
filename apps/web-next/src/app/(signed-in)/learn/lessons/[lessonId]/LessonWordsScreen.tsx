'use client'
import type { LearnerNextStep } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import { LabelText } from '@/design-system/LabelText'
import { Track } from '@/design-system/Track'
import { useFocusTarget } from '@/design-system/useFocusTarget'
import { MicrophoneDenialRegion } from '@/voice/MicrophoneDenialRegion'
import { useMicrophoneDenial } from '@/voice/useMicrophoneDenial'
import { VoiceControls } from '@/voice/VoiceControls'
import { LessonTransition } from '../../LessonTransition'
import type { LessonWords } from './lessonWordsOf'
import { useWordWalk } from './useWordWalk'
import { WayOnLink } from './WayOnLink'
import { WordBlock } from './WordBlock'

export interface LessonWordsScreenProps {
  readonly lesson: LessonWords
  readonly nextStep: LearnerNextStep
}

export function LessonWordsScreen({ lesson, nextStep }: LessonWordsScreenProps): ReactElement {
  const { lessonId, number, theme, words } = lesson
  const { chrome } = usePlayerCopy()
  const { wordIndex, hue, showWord } = useWordWalk(lessonId)
  const wordHeading = useFocusTarget<HTMLHeadingElement>()
  const denial = useMicrophoneDenial()

  const lastIndex = words.length - 1
  const shownIndex = Math.min(wordIndex, lastIndex)
  const isLastWord = shownIndex === lastIndex
  const word = words[shownIndex] ?? words[0]

  const showNextWord = (): void => {
    showWord(shownIndex + 1)
    wordHeading.focus()
  }

  return (
    <LessonTransition lessonId={lessonId}>
      <div className="mx-auto flex w-full max-w-form flex-col gap-4">
        <header className="flex flex-col gap-1">
          <h1 className="m-0 font-sans text-title text-ink">
            <LabelText label={chrome((catalog) => catalog.lessonsLessonTitle({ number }))} />
          </h1>
          <p lang="en" className="m-0 font-sans text-reading text-ink">
            {theme}
          </p>
        </header>
        <Track value={shownIndex + 1} total={words.length} fillClass="fill-action" />
        <WordBlock
          word={word}
          number={shownIndex + 1}
          count={words.length}
          hue={hue}
          headingRef={wordHeading.ref}
        />
        <VoiceControls frame={word.frame} spokenLines={[word.word, word.frame]} denial={denial} />
        <MicrophoneDenialRegion denial={denial} />
        <div className="flex flex-col gap-3">
          {!isLastWord && (
            <Button type="button" tone="go" onClick={showNextWord}>
              <LabelText label={chrome((catalog) => catalog.lessonsLessonWordNext())} />
            </Button>
          )}
          <WayOnLink lessonId={lessonId} nextStep={nextStep} tone={isLastWord ? 'go' : 'door'} />
        </div>
      </div>
    </LessonTransition>
  )
}

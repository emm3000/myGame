import type { WordSupport } from '@mygame/contracts'
import { type ReactElement, useId, useState } from 'react'
import { Button } from '../design-system/Button'
import { blockFocusTargetClass } from '../design-system/focusTargetClass'
import type { useFocusTarget } from '../focus/useFocusTarget'
import type { LessonWord } from './lessonWordsOf'

export interface SupportedWordProps {
  readonly word: LessonWord
  readonly headingId: string
  readonly headingRef: ReturnType<typeof useFocusTarget<HTMLHeadingElement>>['ref']
}

function SupportLine({ support }: { readonly support: WordSupport }): ReactElement {
  return (
    <p lang={support.language} className="m-0 text-reading text-on-block-muted wrap-anywhere">
      {support.text}
    </p>
  )
}

export function SupportedWord({ word, headingId, headingRef }: SupportedWordProps): ReactElement {
  const regionId = useId()
  const [openWord, setOpenWord] = useState<string | null>(null)
  const { support } = word
  const isOnTap = support?.shown === 'onTap'
  const isOpen = openWord === word.word
  return (
    <>
      <h2
        id={headingId}
        ref={headingRef}
        tabIndex={-1}
        lang="en"
        className={`m-0 rounded-sm text-word wrap-anywhere ${blockFocusTargetClass}`}
      >
        {isOnTap ? (
          <Button
            type="button"
            tone="blockWord"
            isExpanded={isOpen}
            controls={regionId}
            onClick={() => setOpenWord(isOpen ? null : word.word)}
          >
            {word.word}
          </Button>
        ) : (
          word.word
        )}
      </h2>
      {support?.shown === 'beside' && <SupportLine support={support} />}
      {isOnTap && (
        <div id={regionId} role="status" aria-live="polite" className="empty:absolute">
          {isOpen && <SupportLine support={support} />}
        </div>
      )}
    </>
  )
}

import { type ReactElement, type Ref, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Block } from '@/design-system/Block'
import type { BlockHue } from '@/design-system/blockHueOf'
import { LabelText } from '@/design-system/LabelText'
import type { LessonWord } from './lessonWordsOf'
import { SupportedWord } from './SupportedWord'
import { WordDrawing } from './WordDrawing'

export interface WordBlockProps {
  readonly word: LessonWord
  readonly number: number
  readonly count: number
  readonly hue: BlockHue
  readonly headingRef: Ref<HTMLHeadingElement>
}

export function WordBlock({ word, number, count, hue, headingRef }: WordBlockProps): ReactElement {
  const headingId = useId()
  const { chrome } = usePlayerCopy()
  return (
    <Block hue={hue} labelledBy={headingId}>
      <p className="m-0 text-label text-on-block-muted tabular-nums">
        <LabelText
          label={chrome((catalog) => catalog.lessonsLessonWordPosition({ number, count }))}
        />
      </p>
      <WordDrawing word={word.word} />
      <SupportedWord word={word} headingId={headingId} headingRef={headingRef} />
      <p lang="en" className="m-0 text-reading wrap-anywhere">
        {word.frame}
      </p>
    </Block>
  )
}

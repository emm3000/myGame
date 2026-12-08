import type { FrameSpan, WordSupport } from '@mygame/contracts'
import { type ReactElement, type ReactNode, type Ref, useId, useState } from 'react'
import { Button } from './Button'
import type { PlainTone } from './buttonClassOf'

export type ReadingGround = 'block' | 'sunken'

export interface ReadingSpan extends FrameSpan {
  readonly isReadWord?: boolean
}

export interface SentenceFoot {
  readonly content: ReactNode
  readonly sentenceRef: Ref<HTMLDivElement> | undefined
}

export interface ReadingSentencesProps {
  readonly sentences: ReadonlyArray<ReadonlyArray<ReadingSpan>>
  readonly ground: ReadingGround
  readonly footOf?: (sentence: ReadonlyArray<ReadingSpan>) => SentenceFoot
}

interface SpanAt {
  readonly sentence: number
  readonly span: number
}

const wordTones: Readonly<Record<ReadingGround, PlainTone>> = {
  block: 'readingWord',
  sunken: 'sunkenReadingWord',
}

const supportClasses: Readonly<Record<ReadingGround, string>> = {
  block: 'text-on-block-muted',
  sunken: 'text-ink-muted',
}

function SupportText({
  support,
  ground,
}: {
  readonly support: WordSupport
  readonly ground: ReadingGround
}): ReactElement {
  return (
    <span lang={support.language} className={`text-gloss ${supportClasses[ground]}`}>
      {support.text}
    </span>
  )
}

function StaticWord({ span }: { readonly span: ReadingSpan }): ReactNode {
  return span.isReadWord === true ? (
    <strong className="font-semibold underline decoration-dotted underline-offset-4">
      {span.text}
    </strong>
  ) : (
    span.text
  )
}

function SpanPiece({
  span,
  ground,
  isOpen,
  regionId,
  onTap,
}: {
  readonly span: ReadingSpan
  readonly ground: ReadingGround
  readonly isOpen: boolean
  readonly regionId: string
  readonly onTap: () => void
}): ReactElement {
  const { support } = span
  if (support === null) {
    return <StaticWord span={span} />
  }
  if (support.shown === 'beside') {
    return (
      <>
        <StaticWord span={span} /> <SupportText support={support} ground={ground} />
      </>
    )
  }
  return (
    <Button
      type="button"
      tone={wordTones[ground]}
      isExpanded={isOpen}
      controls={regionId}
      onClick={onTap}
    >
      {span.isReadWord === true ? (
        <strong className="font-semibold">{span.text}</strong>
      ) : (
        span.text
      )}
    </Button>
  )
}

const isSameSpan = (one: SpanAt | null, other: SpanAt): boolean =>
  one?.sentence === other.sentence && one.span === other.span

const supportAt = (
  sentences: ReadingSentencesProps['sentences'],
  at: SpanAt | null,
): WordSupport | null => {
  const support = at === null ? null : (sentences[at.sentence]?.[at.span]?.support ?? null)
  return support?.shown === 'onTap' ? support : null
}

export function ReadingSentences({ sentences, ground, footOf }: ReadingSentencesProps): ReactNode {
  const supportIdPrefix = useId()
  const [tapped, setTapped] = useState<SpanAt | null>(null)
  const openSupport = supportAt(sentences, tapped)
  const toggle = (at: SpanAt): void => setTapped((current) => (isSameSpan(current, at) ? null : at))
  return sentences.map((spans, sentence) => {
    const regionId = `${supportIdPrefix}-${sentence}`
    const foot = footOf?.(spans)
    return (
      // biome-ignore lint/suspicious/noArrayIndexKey: a reading's sentences are content that never reorders
      <div key={sentence} ref={foot?.sentenceRef} className="flex flex-col gap-1">
        <p lang="en" className="m-0 text-reading wrap-anywhere">
          {spans.map((span, index) => (
            <SpanPiece
              // biome-ignore lint/suspicious/noArrayIndexKey: a sentence's spans are content that never reorders
              key={index}
              span={span}
              ground={ground}
              isOpen={isSameSpan(tapped, { sentence, span: index })}
              regionId={regionId}
              onTap={() => toggle({ sentence, span: index })}
            />
          ))}
        </p>
        <p id={regionId} role="status" aria-live="polite" className="m-0 empty:absolute">
          {openSupport !== null && tapped?.sentence === sentence && (
            <SupportText support={openSupport} ground={ground} />
          )}
        </p>
        {foot?.content}
      </div>
    )
  })
}

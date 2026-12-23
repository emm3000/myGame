import type { FrameSpan } from '@mygame/contracts'
import { type ReactElement, useId } from 'react'
import { Block } from '@/design-system/Block'
import { blockHueOf, hueClassOf } from '@/design-system/blockHueOf'
import type { LineLanguage } from '@/design-system/Label'
import { Track } from '@/design-system/Track'
import type { ReviewWalk } from './useReviewWalk'

export interface ReviewBlockProps {
  readonly cue: string
  readonly cueLanguage: LineLanguage
  readonly frame: ReadonlyArray<FrameSpan>
  readonly dueCount: number
  readonly walk: ReviewWalk
  readonly isAnswered: boolean
}

const cardsBehind = [
  { place: 2, turn: 'rotate-2' },
  { place: 1, turn: '-rotate-2' },
]

export function ReviewBlock({
  cue,
  cueLanguage,
  frame,
  dueCount,
  walk,
  isAnswered,
}: ReviewBlockProps): ReactElement {
  const cueId = useId()
  const { cardsBefore, isDealt } = walk
  return (
    <>
      <Track
        value={cardsBefore + (isAnswered ? 1 : 0)}
        total={cardsBefore + dueCount}
        fillClass="fill-action"
      />
      <div className="relative isolate">
        {cardsBehind
          .filter(({ place }) => place < dueCount)
          .map(({ place, turn }) => (
            <div
              key={place}
              aria-hidden="true"
              data-stacked-hue={blockHueOf(cardsBefore + place)}
              className={`absolute inset-0 -z-10 rounded-lg ${turn} ${hueClassOf(blockHueOf(cardsBefore + place))}`}
            />
          ))}
        <div
          data-registers={isDealt ? 'deal' : undefined}
          className={
            isDealt ? 'motion-safe:transition-deal motion-safe:starting:-rotate-2' : undefined
          }
        >
          <Block hue={blockHueOf(cardsBefore)} labelledBy={cueId}>
            <h2 id={cueId} lang={cueLanguage} className="m-0 text-word wrap-anywhere">
              {cue}
            </h2>
            <p lang="en" className="m-0 text-reading wrap-anywhere">
              {frame.map(({ text }) => text).join('')}
            </p>
          </Block>
        </div>
      </div>
    </>
  )
}

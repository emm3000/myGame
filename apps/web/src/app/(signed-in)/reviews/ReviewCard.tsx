import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { formatQuantity } from '@/design-system/formatQuantity'
import { LabelText } from '@/design-system/LabelText'
import { LiveRegion } from '@/design-system/LiveRegion'
import type { Lesson } from '@/learner/Lesson'
import type { CardOnScreen } from './CardOnScreen'
import { RecallCard } from './RecallCard'
import { RecognitionCard } from './RecognitionCard'
import type { ReviewWalk } from './useReviewWalk'

export interface ReviewCardProps {
  readonly card: CardOnScreen
  readonly walk: ReviewWalk
  readonly lessons: ReadonlyArray<Lesson>
}

export function ReviewCard({ card, walk, lessons }: ReviewCardProps): ReactElement {
  const { chrome } = usePlayerCopy()
  const { review, dueCount } = card
  const { cardsBefore, isDealt } = walk
  const dueLine = chrome((catalog) => catalog.reviewDueCount({ count: formatQuantity(dueCount) }))
  const rest = { dueCount, walk, lessons }
  return (
    <div className="flex flex-col gap-4">
      <p className="m-0 font-sans text-caption text-ink-muted">
        <LabelText label={dueLine} />
      </p>
      <LiveRegion labels={isDealt ? [dueLine] : []} sequence={cardsBefore} />
      {review.mode === 'recognition' ? (
        <RecognitionCard key={cardsBefore} review={review} {...rest} />
      ) : (
        <RecallCard key={cardsBefore} review={review} {...rest} />
      )}
    </div>
  )
}

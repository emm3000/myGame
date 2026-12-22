import type { Lesson } from '@/learner/Lesson'
import type { ReviewHere } from './CardOnScreen'
import type { ReviewWalk } from './useReviewWalk'

export interface CardProps<Mode extends ReviewHere['mode']> {
  readonly review: Extract<ReviewHere, { readonly mode: Mode }>
  readonly dueCount: number
  readonly walk: ReviewWalk
  readonly lessons: ReadonlyArray<Lesson>
}

import type { DueReview } from '@mygame/contracts'

export type ReviewHere = Exclude<DueReview, { readonly mode: 'sentence' }>

export interface CardOnScreen {
  readonly review: ReviewHere
  readonly dueCount: number
  readonly isLessonReady: boolean
}

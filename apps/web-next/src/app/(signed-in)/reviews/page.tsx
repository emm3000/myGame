import type { ReactElement } from 'react'
import { readLearner, readReviews } from '@/api/readApi'
import { ReviewsScreen } from './ReviewsScreen'

export default async function ReviewsPage(): Promise<ReactElement> {
  const [learner, reviews] = await Promise.all([
    readLearner(),
    readReviews().catch(() => 'failed' as const),
  ])
  return <ReviewsScreen lessons={learner.lessons} reviews={reviews} />
}

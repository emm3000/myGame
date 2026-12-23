import { en } from '@mygame/catalog'
import type { Metadata } from 'next'
import type { ReactElement } from 'react'
import { readLearner, readReviews } from '@/api/readApi'
import { ReviewsScreen } from './ReviewsScreen'

export const metadata: Metadata = { title: en.reviewTitle() }

export default async function ReviewsPage(): Promise<ReactElement> {
  const [learner, reviews] = await Promise.all([
    readLearner(),
    readReviews().catch(() => 'failed' as const),
  ])
  return <ReviewsScreen lessons={learner.lessons} reviews={reviews} />
}

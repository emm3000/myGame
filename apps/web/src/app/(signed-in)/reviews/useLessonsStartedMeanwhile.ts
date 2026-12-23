import type { Reviews } from '@mygame/contracts'
import { useState } from 'react'

export function useLessonsStartedMeanwhile(reviews: Reviews | 'failed'): ReadonlyArray<string> {
  const [onOpening] = useState(reviews)
  if (onOpening === 'failed' || reviews === 'failed') {
    return []
  }
  return reviews.readFirst.filter((lessonId) => !onOpening.readFirst.includes(lessonId))
}

import type { ApiError, LearnerOverview } from '@mygame/contracts'
import { useCallback, useRef, useState } from 'react'
import type { ApiClient, ApiRefusal } from '../api/apiClient'

export interface RefusedLessonStart {
  readonly lessonId: string
  readonly refusal: ApiRefusal
  readonly error: ApiError | undefined
}

export interface LessonStart {
  readonly isStarting: boolean
  readonly refused: RefusedLessonStart | undefined
  readonly start: (lessonId: string) => void
}

export function useLessonStart(
  apiClient: ApiClient,
  onStarted: (learner: LearnerOverview, lessonId: string) => void,
): LessonStart {
  const [isStarting, setIsStarting] = useState(false)
  const [refused, setRefused] = useState<RefusedLessonStart>()
  const isInFlight = useRef(false)

  const run = useCallback(
    async (lessonId: string): Promise<void> => {
      if (isInFlight.current) {
        return
      }
      isInFlight.current = true
      setIsStarting(true)
      setRefused(undefined)
      const outcome = await apiClient.startLesson(lessonId)
      isInFlight.current = false
      setIsStarting(false)
      if (outcome.ok) {
        onStarted(outcome.value, lessonId)
        return
      }
      setRefused({ lessonId, refusal: outcome.refusal, error: outcome.error })
    },
    [apiClient, onStarted],
  )

  return { isStarting, refused, start: (lessonId) => void run(lessonId) }
}

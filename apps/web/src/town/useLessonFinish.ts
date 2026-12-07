import type { TownOverview } from '@mygame/contracts'
import { useEffect, useRef, useState } from 'react'
import { lessonFinishedBetween } from './lessonFinishedBetween'

export interface LessonFinish {
  readonly lessonId: string | undefined
  readonly sequence: number
}

export function useLessonFinish(overview: TownOverview | undefined): LessonFinish {
  const [finish, setFinish] = useState<LessonFinish>({ lessonId: undefined, sequence: 0 })
  const heldOverview = useRef(overview)

  useEffect(() => {
    if (overview === undefined) {
      return
    }
    const lessonId =
      heldOverview.current === undefined
        ? undefined
        : lessonFinishedBetween(heldOverview.current, overview)
    heldOverview.current = overview
    if (lessonId !== undefined) {
      setFinish(({ sequence }) => ({ lessonId, sequence: sequence + 1 }))
    }
  }, [overview])

  return finish
}

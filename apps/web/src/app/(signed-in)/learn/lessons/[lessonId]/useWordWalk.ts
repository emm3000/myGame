import { useLayoutEffect, useState } from 'react'
import { type BlockHue, blockHueOf } from '@/design-system/blockHueOf'
import { useLessonWalk } from '../LessonWalkProvider'

export interface WordWalk {
  readonly wordIndex: number
  readonly hue: BlockHue
  readonly showWord: (wordIndex: number) => void
}

export function useWordWalk(lessonId: string): WordWalk {
  const { hueIndex, changeHue, leaveLesson } = useLessonWalk()
  const [wordIndex, setWordIndex] = useState(0)

  const showWord = (index: number): void => {
    setWordIndex(index)
    changeHue()
  }

  useLayoutEffect(() => {
    const onLessonClosed = (): void => leaveLesson(lessonId)
    return onLessonClosed
  }, [leaveLesson, lessonId])

  return { wordIndex, hue: blockHueOf(hueIndex), showWord }
}

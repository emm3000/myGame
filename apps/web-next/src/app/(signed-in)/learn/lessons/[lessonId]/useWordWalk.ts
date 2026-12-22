import { useEffect, useState } from 'react'
import { type BlockHue, blockHueOf } from '@/design-system/blockHueOf'
import { useLessonWalk } from '../LessonWalkProvider'

export interface WordWalk {
  readonly wordIndex: number
  readonly hue: BlockHue
  readonly showWord: (wordIndex: number) => void
}

export function useWordWalk(lessonId: string): WordWalk {
  const { nextHueIndex, rememberWord } = useLessonWalk()
  const [firstHueIndex] = useState(nextHueIndex)
  const [wordIndex, showWord] = useState(0)
  const hueIndex = firstHueIndex + wordIndex

  useEffect(() => rememberWord(lessonId, hueIndex), [rememberWord, lessonId, hueIndex])

  return { wordIndex, hue: blockHueOf(hueIndex), showWord }
}

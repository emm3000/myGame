'use client'
import {
  createContext,
  type ReactElement,
  type ReactNode,
  useCallback,
  useContext,
  useState,
} from 'react'

interface LessonWalk {
  readonly leftLessonIds: ReadonlyArray<string>
  readonly hueIndex: number
  readonly changeHue: () => void
  readonly leaveLesson: (lessonId: string) => void
}

const LessonWalkContext = createContext<LessonWalk | undefined>(undefined)

export function LessonWalkProvider({ children }: { readonly children: ReactNode }): ReactElement {
  const [leftLessonIds, setLeftLessonIds] = useState<ReadonlyArray<string>>([])
  const [hueIndex, setHueIndex] = useState(0)

  const changeHue = useCallback((): void => setHueIndex((index) => index + 1), [])

  const leaveLesson = useCallback(
    (lessonId: string): void => {
      setLeftLessonIds((left) => [...left, lessonId])
      changeHue()
    },
    [changeHue],
  )

  return (
    <LessonWalkContext value={{ leftLessonIds, hueIndex, changeHue, leaveLesson }}>
      {children}
    </LessonWalkContext>
  )
}

export function useLessonWalk(): LessonWalk {
  const walk = useContext(LessonWalkContext)
  if (walk === undefined) {
    throw new Error('useLessonWalk needs the layout of learn/lessons above it')
  }
  return walk
}

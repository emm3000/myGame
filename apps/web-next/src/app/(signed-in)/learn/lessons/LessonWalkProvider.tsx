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
  readonly openedLessonIds: ReadonlyArray<string>
  readonly nextHueIndex: number
  readonly rememberWord: (lessonId: string, hueIndex: number) => void
}

const LessonWalkContext = createContext<LessonWalk | undefined>(undefined)

export function LessonWalkProvider({ children }: { readonly children: ReactNode }): ReactElement {
  const [openedLessonIds, setOpenedLessonIds] = useState<ReadonlyArray<string>>([])
  const [nextHueIndex, setNextHueIndex] = useState(0)

  const rememberWord = useCallback((lessonId: string, hueIndex: number): void => {
    setOpenedLessonIds((opened) => (opened.includes(lessonId) ? opened : [...opened, lessonId]))
    setNextHueIndex(hueIndex + 1)
  }, [])

  return (
    <LessonWalkContext value={{ openedLessonIds, nextHueIndex, rememberWord }}>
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

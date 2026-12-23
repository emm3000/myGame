import type { ReactElement, ReactNode } from 'react'
import { LessonWalkProvider } from './LessonWalkProvider'

export default function LessonsLayout({
  children,
}: {
  readonly children: ReactNode
}): ReactElement {
  return <LessonWalkProvider>{children}</LessonWalkProvider>
}

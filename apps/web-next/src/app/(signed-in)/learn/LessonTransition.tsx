import { type ReactElement, type ReactNode, ViewTransition } from 'react'

export interface LessonTransitionProps {
  readonly lessonId: string
  readonly children: ReactNode
}

export function LessonTransition({ lessonId, children }: LessonTransitionProps): ReactElement {
  return (
    <ViewTransition name={lessonId} share="auto" default="none">
      {children}
    </ViewTransition>
  )
}

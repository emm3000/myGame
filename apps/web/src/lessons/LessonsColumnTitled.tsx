import type { ReactElement, ReactNode } from 'react'
import { LessonsTitled } from './LessonsTitled'

export function LessonsColumnTitled({ children }: { readonly children: ReactNode }): ReactElement {
  return (
    <div className="mx-auto w-full max-w-form">
      <LessonsTitled>{children}</LessonsTitled>
    </div>
  )
}

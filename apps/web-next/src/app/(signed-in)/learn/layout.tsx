import type { ReactNode } from 'react'
import './lessons/[lessonId]/page'

export default function LearnLayout({ children }: { readonly children: ReactNode }): ReactNode {
  return children
}

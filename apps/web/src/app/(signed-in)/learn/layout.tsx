import type { ReactNode } from 'react'
// Loads the lesson's code with Learn, so Study draws no loading screen: https://github.com/emm3000/myGame/issues/3170
import './lessons/[lessonId]/page'

export default function LearnLayout({ children }: { readonly children: ReactNode }): ReactNode {
  return children
}

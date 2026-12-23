'use client'
import type { ReactElement } from 'react'
import SignedInFailed from '../../../error'
import { LearnTitled } from '../../LearnTitled'

export default function LessonFailed({ retry }: { readonly retry: () => void }): ReactElement {
  return (
    <LearnTitled>
      <SignedInFailed retry={retry} />
    </LearnTitled>
  )
}

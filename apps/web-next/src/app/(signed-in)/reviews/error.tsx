'use client'
import type { ReactElement } from 'react'
import { useTryAgain } from '@/api/useTryAgain'
import { useTryAgainOnReturn } from '@/api/useTryAgainOnReturn'
import { ReviewsFailed } from './ReviewsFailed'
import { ReviewsTitled } from './ReviewsTitled'

export default function ReviewsCrashed({ retry }: { readonly retry: () => void }): ReactElement {
  const { isTrying, tryAgain } = useTryAgain(retry)
  useTryAgainOnReturn(tryAgain)
  return (
    <ReviewsTitled>
      <ReviewsFailed isTrying={isTrying} tryAgain={tryAgain} />
    </ReviewsTitled>
  )
}

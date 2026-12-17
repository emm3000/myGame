import type { ReactElement } from 'react'
import { lineLabelOf } from '../design-system/lineLabelOf'
import { ReadFailed } from '../design-system/ReadFailed'
import { workingStateOf } from '../design-system/workingStateOf'
import type { SignedOutCopy } from './SignedOutCopy'

export interface SessionReadFailedScreenProps {
  readonly copy: SignedOutCopy
  readonly isRetrying: boolean
  readonly onRetry: () => void
}

export function SessionReadFailedScreen({
  copy: { catalog, language },
  isRetrying,
  onRetry,
}: SessionReadFailedScreenProps): ReactElement {
  return (
    <main className="min-h-screen bg-surface px-5 py-2 text-ink md:px-8">
      <div className="mx-auto flex w-full max-w-form flex-col gap-2">
        <div className="flex min-h-control items-center">
          <h1 className="m-0 font-sans text-headline text-ink">{catalog.shellTitle()}</h1>
        </div>
        <ReadFailed
          message={lineLabelOf(catalog.refusalUnexpected(), language)}
          retryLabel={lineLabelOf(catalog.lessonsTryAgain(), language)}
          retryState={workingStateOf(isRetrying, lineLabelOf(catalog.lessonsLoading(), language))}
          onRetry={onRetry}
        />
      </div>
    </main>
  )
}

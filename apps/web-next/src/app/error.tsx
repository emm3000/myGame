'use client'
import { en, es } from '@mygame/catalog'
import { type ReactElement, useTransition } from 'react'
import { isApiAnswering } from '@/api/isApiAnswering'
import { useSignedOutLanguage } from '@/copy/useSignedOutLanguage'
import { lineLabelOf } from '@/design-system/lineLabelOf'
import { ReadFailed } from '@/design-system/ReadFailed'
import { workingStateOf } from '@/design-system/workingStateOf'

export interface AppFailedProps {
  readonly retry: () => void
}

export default function AppFailed({ retry }: AppFailedProps): ReactElement | null {
  const language = useSignedOutLanguage()
  const [isRetrying, startRetrying] = useTransition()

  if (language === undefined) {
    return null
  }

  const readAgain = (): void => startRetrying(retry)

  const tryAgain = (): void =>
    startRetrying(async () => {
      if (await isApiAnswering()) {
        readAgain()
      }
    })

  const catalog = language === 'es' ? es : en
  return (
    <main lang={language} className="min-h-screen bg-surface px-5 py-2 text-ink md:px-8">
      <div className="mx-auto flex w-full max-w-form flex-col gap-2">
        <div className="flex min-h-control items-center">
          <h1 className="m-0 font-sans text-headline text-ink">{catalog.shellTitle()}</h1>
        </div>
        <ReadFailed
          message={lineLabelOf(catalog.refusalUnexpected(), language)}
          retryLabel={lineLabelOf(catalog.lessonsTryAgain(), language)}
          retryState={workingStateOf(isRetrying, lineLabelOf(catalog.lessonsLoading(), language))}
          onRetry={tryAgain}
        />
      </div>
    </main>
  )
}

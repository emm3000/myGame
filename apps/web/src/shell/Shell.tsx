'use client'
import type { LearnerOverview, Player } from '@mygame/contracts'
import { usePathname } from 'next/navigation'
import type { ReactElement, ReactNode } from 'react'
import { resendVerification } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { dueCountOf } from './dueCountOf'
import { NavigationBar } from './NavigationBar'
import { RetainedWordsRing } from './RetainedWordsRing'
import { ShellHeaderStart } from './ShellHeaderStart'
import { SpokenRise } from './SpokenRise'
import { shellFrameOf } from './shellFrameOf'
import { useRetainedRise } from './useRetainedRise'
import { VerificationBanner } from './VerificationBanner'

export interface ShellProps {
  readonly player: Player
  readonly learner: LearnerOverview
  readonly children: ReactNode
}

const columnClass = 'mx-auto w-full max-w-form'

export function Shell({ player, learner, children }: ShellProps): ReactElement {
  const frame = shellFrameOf(usePathname())
  const rise = useRetainedRise(learner)
  const resend = useSend(resendVerification)
  const { retainedWords } = learner.learning
  return (
    <div className="flex min-h-screen flex-col bg-surface text-ink">
      <header className="px-5 py-2 md:px-8">
        <div className={`${columnClass} flex items-center justify-between gap-4`}>
          <div className="flex min-h-control min-w-0 flex-1 items-center">
            <ShellHeaderStart frame={frame} />
          </div>
          {retainedWords !== null && (
            <RetainedWordsRing
              {...retainedWords}
              countBefore={rise?.countBefore ?? retainedWords.count}
            />
          )}
        </div>
      </header>
      <SpokenRise rise={rise} readAt={learner.readAt} />
      <main className="grow px-5 pt-2 pb-6 font-sans text-body text-ink-muted md:px-8">
        <div className={columnClass}>{children}</div>
      </main>
      {frame.kind !== 'task' && (
        <div className="sticky bottom-0">
          {!player.emailVerified && <VerificationBanner resend={resend} />}
          <NavigationBar openTab={frame.tab} dueCount={dueCountOf(learner)} />
        </div>
      )}
    </div>
  )
}

import type { LearnerOverview, Player, TownOverview } from '@mygame/contracts'
import type { ReactElement, ReactNode } from 'react'
import type { ResendVerification } from '../verification/useResendVerification'
import { VerificationBanner } from '../verification/VerificationBanner'
import { NavigationBar } from './NavigationBar'
import { RetainedWordsRing } from './RetainedWordsRing'
import { ShellHeaderStart } from './ShellHeaderStart'
import type { ShellFrame } from './shellFrameOf'

export interface AppShellProps {
  readonly player: Player
  readonly verification: ResendVerification
  readonly town: TownOverview | undefined
  readonly retainedWords: LearnerOverview['learning']['retainedWords']
  readonly ringCountBefore: number | undefined
  readonly frame: ShellFrame
  readonly dueCount: number
  readonly spokenLines: ReactNode
  readonly children: ReactNode
}

const columnClass = 'mx-auto w-full max-w-form'

export function AppShell({
  player,
  verification,
  town,
  retainedWords,
  ringCountBefore,
  frame,
  dueCount,
  spokenLines,
  children,
}: AppShellProps): ReactElement {
  return (
    <div className="flex min-h-screen flex-col bg-surface text-ink">
      <header className="px-5 py-2 md:px-8">
        <div className={`${columnClass} flex items-center justify-between gap-4`}>
          <div className="flex min-h-control min-w-0 flex-1 items-center">
            <ShellHeaderStart frame={frame} town={town} />
          </div>
          {retainedWords !== null && (
            <RetainedWordsRing
              {...retainedWords}
              countBefore={ringCountBefore ?? retainedWords.count}
            />
          )}
        </div>
      </header>
      {spokenLines}
      <main className="grow px-5 pt-2 pb-6 font-sans text-body text-ink-muted md:px-8">
        <div className={columnClass}>{children}</div>
      </main>
      <div className="sticky bottom-0">
        {!player.emailVerified && frame.kind !== 'loadingToday' && frame.kind !== 'task' && (
          <VerificationBanner {...verification} />
        )}
        {(frame.kind === 'tabRoot' || frame.kind === 'place') && (
          <NavigationBar openTab={frame.tab} dueCount={dueCount} />
        )}
      </div>
    </div>
  )
}

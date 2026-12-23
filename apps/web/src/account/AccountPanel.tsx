import type { ReactElement, ReactNode } from 'react'
import { useSignedOutCopy } from '@/copy/useSignedOutCopy'
import { Panel } from '@/design-system/Panel'
import { LanguageSwitch } from './LanguageSwitch'

export interface AccountPanelProps {
  readonly title: string
  readonly lead?: string
  readonly children: ReactNode
  readonly footer?: ReactNode
}

export function AccountPanel({ title, lead, children, footer }: AccountPanelProps): ReactElement {
  const { catalog } = useSignedOutCopy()
  return (
    <div className="flex min-h-screen flex-col items-center bg-surface px-4 py-12 text-ink">
      <main className="w-full max-w-sm">
        <Panel element="section" toneClass="bg-surface-raised" spacingClass="gap-6 p-6">
          <div className="-mb-2 flex items-center justify-between gap-4">
            <p className="m-0 font-sans text-title text-action">{catalog.shellTitle()}</p>
            <LanguageSwitch />
          </div>
          <h1 className="m-0 font-sans text-display text-ink">{title}</h1>
          {lead !== undefined && (
            <p className="m-0 -mt-2 font-sans text-body text-ink-muted">{lead}</p>
          )}
          <div className="flex flex-col gap-4">{children}</div>
          {footer !== undefined && (
            <p className="m-0 flex flex-wrap items-baseline gap-2 font-sans text-caption text-ink-muted">
              {footer}
            </p>
          )}
        </Panel>
      </main>
    </div>
  )
}

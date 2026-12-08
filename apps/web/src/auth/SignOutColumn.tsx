import { useNavigate } from '@tanstack/react-router'
import type { ReactElement, ReactNode } from 'react'
import type { ApiClient } from '../api/apiClient'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { LabelText } from '../design-system/LabelText'
import { useBrowserRecorder } from '../voice/useBrowserRecorder'

interface SignOutColumnProps {
  readonly apiClient: ApiClient
  readonly children: ReactNode
}

export function SignOutColumn({ apiClient, children }: SignOutColumnProps): ReactElement {
  const navigate = useNavigate()
  const { deleteTakes } = useBrowserRecorder()
  const { fixedCopy } = usePlayerCopy()
  const signOut = async (): Promise<void> => {
    await Promise.all([deleteTakes(), apiClient.signOut()])
    await navigate({ to: '/sign-in' })
  }
  return (
    <div className="mx-auto flex w-full max-w-form flex-col gap-6">
      {children}
      <div className="-ml-1 flex">
        <Button type="button" tone="link" onClick={signOut}>
          <LabelText label={fixedCopy((catalog) => catalog.shellSignOut())} />
        </Button>
      </div>
    </div>
  )
}

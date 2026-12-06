import type { ReactElement } from 'react'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { NoticeBanner, type NoticeOutcome } from '../design-system/NoticeBanner'
import { refusalLineOf } from '../refusals/refusalLineOf'
import type { ResendState, ResendVerification } from './useResendVerification'

const outcomeOf = (
  state: ResendState,
  fixedCopy: PlayerCopy['fixedCopy'],
): NoticeOutcome | undefined => {
  switch (state.kind) {
    case 'idle':
    case 'sending':
      return undefined
    case 'sent':
      return { kind: 'sent', message: fixedCopy((catalog) => catalog.verificationBannerSent()) }
    case 'refused':
      return {
        kind: 'failed',
        message: fixedCopy((catalog) => refusalLineOf(catalog, state.refusal)),
      }
    default: {
      const unreachable: never = state
      return unreachable
    }
  }
}

export function VerificationBanner({ state, resend }: ResendVerification): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <NoticeBanner
      line={fixedCopy((catalog) => catalog.verificationBannerLine())}
      actionLabel={fixedCopy((catalog) => catalog.verificationBannerResend())}
      isBusy={state.kind === 'sending'}
      workingLine={fixedCopy((catalog) => catalog.authSending())}
      onAction={resend}
      outcome={outcomeOf(state, fixedCopy)}
    />
  )
}

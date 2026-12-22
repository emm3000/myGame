import type { ReactElement } from 'react'
import type { SendOutcome } from '@/api/sendApi'
import type { Send } from '@/api/useSend'
import type { FixedCopyCatalog, PlayerCopy } from '@/copy/PlayerCopy'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { NoticeBanner, type NoticeOutcome } from '@/design-system/NoticeBanner'

export interface VerificationBannerProps {
  readonly resend: Send
}

const noticeOf = (
  outcome: SendOutcome | undefined,
  { fixedCopy }: PlayerCopy,
): NoticeOutcome | undefined => {
  if (outcome === undefined) {
    return undefined
  }
  if (outcome.kind === 'accepted') {
    return { kind: 'sent', message: fixedCopy((catalog) => catalog.verificationBannerSent()) }
  }
  const refusedLine = (catalog: FixedCopyCatalog): string =>
    outcome.refusal.kind === 'MailNotSent'
      ? catalog.refusalMailNotSent()
      : catalog.refusalUnexpected()
  return { kind: 'failed', message: fixedCopy(refusedLine) }
}

export function VerificationBanner({ resend }: VerificationBannerProps): ReactElement {
  const copy = usePlayerCopy()
  return (
    <NoticeBanner
      line={copy.fixedCopy((catalog) => catalog.verificationBannerLine())}
      actionLabel={copy.fixedCopy((catalog) => catalog.verificationBannerResend())}
      isBusy={resend.isSending}
      workingLine={copy.fixedCopy((catalog) => catalog.authSending())}
      onAction={resend.send}
      outcome={noticeOf(resend.outcome, copy)}
    />
  )
}

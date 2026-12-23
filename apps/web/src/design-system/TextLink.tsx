import Link from 'next/link'
import type { ReactElement, ReactNode } from 'react'
import type { Address } from './Address'
import { focusTargetClass } from './focusTargetClass'

export interface TextLinkProps {
  readonly href: Address
  readonly loadsPage?: boolean
  readonly children: ReactNode
}

export function TextLink({ href, loadsPage = false, children }: TextLinkProps): ReactElement {
  const Anchor = loadsPage ? 'a' : Link
  return (
    <Anchor
      href={href}
      className={`inline-flex min-h-control items-center rounded-sm font-sans text-ink text-label underline underline-offset-2 ${focusTargetClass}`}
    >
      {children}
    </Anchor>
  )
}

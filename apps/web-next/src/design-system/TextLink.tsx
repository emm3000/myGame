import Link from 'next/link'
import type { ReactElement, ReactNode } from 'react'
import { focusTargetClass } from './focusTargetClass'

export interface TextLinkProps {
  readonly href: string
  readonly children: ReactNode
}

export function TextLink({ href, children }: TextLinkProps): ReactElement {
  return (
    <Link
      href={href}
      className={`inline-flex min-h-control items-center rounded-sm font-sans text-ink text-label underline underline-offset-2 ${focusTargetClass}`}
    >
      {children}
    </Link>
  )
}

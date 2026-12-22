import Link from 'next/link'
import type { ReactElement, ReactNode } from 'react'
import { type ActionTone, buttonClassOf } from './buttonClassOf'
import { ForwardIcon } from './icons/ForwardIcon'

export type LinkTone = ActionTone | 'door'

export interface ButtonLinkProps {
  readonly href: string
  readonly tone: LinkTone
  readonly children: ReactNode
}

export function ButtonLink({ href, tone, children }: ButtonLinkProps): ReactElement {
  const isDoor = tone === 'door'
  return (
    <Link
      href={href}
      data-tone={tone}
      className={`no-underline ${buttonClassOf(isDoor ? 'outlined' : tone, 'can')}`}
    >
      {children}
      {isDoor && <ForwardIcon sizeClass="size-icon-small" />}
    </Link>
  )
}

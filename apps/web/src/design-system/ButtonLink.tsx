import Link from 'next/link'
import type { ReactElement, ReactNode } from 'react'
import type { Address } from './Address'
import { type ActionTone, buttonClassOf } from './buttonClassOf'
import { ForwardIcon } from './icons/ForwardIcon'

export type LinkTone = ActionTone | 'door'

export interface ButtonLinkProps {
  readonly href: Address
  readonly tone: LinkTone
  readonly loadsPage?: boolean
  readonly children: ReactNode
}

export function ButtonLink({
  href,
  tone,
  loadsPage = false,
  children,
}: ButtonLinkProps): ReactElement {
  const isDoor = tone === 'door'
  const Anchor = loadsPage ? 'a' : Link
  return (
    <Anchor
      href={href}
      data-tone={tone}
      className={`no-underline ${buttonClassOf(isDoor ? 'outlined' : tone, 'can')}`}
    >
      {children}
      {isDoor && <ForwardIcon sizeClass="size-icon-small" />}
    </Anchor>
  )
}

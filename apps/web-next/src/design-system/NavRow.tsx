import Link, { type LinkProps } from 'next/link'
import type { ReactElement, ReactNode } from 'react'
import type { Address } from './Address'
import { buttonClassOf } from './buttonClassOf'
import { NavRowFace } from './NavRowFace'

export interface NavRowProps extends Pick<LinkProps<Address>, 'prefetch' | 'onNavigate'> {
  readonly href: Address
  readonly children: ReactNode
}

export function NavRow({ children, ...link }: NavRowProps): ReactElement {
  return (
    <Link {...link} className={`no-underline ${buttonClassOf('row', 'can')}`}>
      <NavRowFace>{children}</NavRowFace>
    </Link>
  )
}

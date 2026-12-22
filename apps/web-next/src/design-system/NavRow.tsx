import Link from 'next/link'
import type { ReactElement, ReactNode } from 'react'
import { buttonClassOf } from './buttonClassOf'
import { NavRowFace } from './NavRowFace'

export interface NavRowProps {
  readonly href: string
  readonly children: ReactNode
}

export function NavRow({ href, children }: NavRowProps): ReactElement {
  return (
    <Link href={href} className={`no-underline ${buttonClassOf('row', 'can')}`}>
      <NavRowFace>{children}</NavRowFace>
    </Link>
  )
}

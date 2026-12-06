import { createLink, type LinkComponent } from '@tanstack/react-router'
import type { ComponentProps, ReactElement } from 'react'
import { buttonClassOf } from './buttonClassOf'
import { NavRowFace } from './NavRowFace'

function NavRowAnchor({
  children,
  ...props
}: Omit<ComponentProps<'a'>, 'className'>): ReactElement {
  return (
    <a {...props} className={`no-underline ${buttonClassOf('row', 'can')}`}>
      <NavRowFace>{children}</NavRowFace>
    </a>
  )
}

export const NavRow: LinkComponent<typeof NavRowAnchor> = createLink(NavRowAnchor)

import type { ReactElement, ReactNode } from 'react'
import { ForwardIcon } from './icons/ForwardIcon'

export function NavRowFace({ children }: { readonly children: ReactNode }): ReactElement {
  return (
    <>
      <span className="flex min-w-0 grow flex-col items-start gap-1">{children}</span>
      <ForwardIcon sizeClass="size-icon" />
    </>
  )
}

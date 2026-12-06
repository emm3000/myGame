import type { ReactElement } from 'react'
import { IconFrame, type IconFrameProps } from './IconFrame'

export function LockIcon({ sizeClass }: Pick<IconFrameProps, 'sizeClass'>): ReactElement {
  return (
    <IconFrame sizeClass={sizeClass} name="lock">
      <path d="M6.5 11h11v9h-11z" />
      <path d="M9 11V8a3 3 0 0 1 6 0v3" />
      <path d="M12 14.5v2" />
    </IconFrame>
  )
}

import type { ReactElement } from 'react'
import { IconFrame, type IconFrameProps } from './IconFrame'

export function ForwardIcon({ sizeClass }: Pick<IconFrameProps, 'sizeClass'>): ReactElement {
  return (
    <IconFrame sizeClass={sizeClass} name="forward">
      <path d="m9 6 6 6-6 6" />
    </IconFrame>
  )
}

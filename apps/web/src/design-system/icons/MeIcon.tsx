import type { ReactElement } from 'react'
import { IconFrame, type IconFrameProps } from './IconFrame'

export function MeIcon({ sizeClass }: Pick<IconFrameProps, 'sizeClass'>): ReactElement {
  return (
    <IconFrame sizeClass={sizeClass}>
      <path d="M8 8a4 4 0 1 0 8 0 4 4 0 1 0-8 0M4.5 20.5c1-3.5 4-5.5 7.5-5.5s6.5 2 7.5 5.5" />
    </IconFrame>
  )
}

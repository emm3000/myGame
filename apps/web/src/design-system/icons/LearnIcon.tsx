import type { ReactElement } from 'react'
import { IconFrame, type IconFrameProps } from './IconFrame'

export function LearnIcon({ sizeClass }: Pick<IconFrameProps, 'sizeClass'>): ReactElement {
  return (
    <IconFrame sizeClass={sizeClass}>
      <path d="M3.5 5.5c3-1 6-1 8.5.5 2.5-1.5 5.5-1.5 8.5-.5V19c-3-1-6-1-8.5.5-2.5-1.5-5.5-1.5-8.5-.5zM12 6v13.5" />
    </IconFrame>
  )
}

import type { ReactElement } from 'react'
import { IconFrame, type IconFrameProps } from './IconFrame'

export function TownIcon({ sizeClass }: Pick<IconFrameProps, 'sizeClass'>): ReactElement {
  return (
    <IconFrame sizeClass={sizeClass}>
      <path d="M3.5 11 12 4l8.5 7M6 9.5V20h12V9.5M10 20v-5h4v5" />
    </IconFrame>
  )
}

import type { ReactElement, ReactNode } from 'react'
import { Block } from '../design-system/Block'
import { SealIcon } from '../design-system/icons/SealIcon'

export interface AchievementProps {
  readonly labelledBy: string
  readonly children: ReactNode
}

export function Achievement({ labelledBy, children }: AchievementProps): ReactElement {
  return (
    <Block hue="peach" labelledBy={labelledBy}>
      <div className="flex gap-3">
        <SealIcon />
        <div className="flex min-w-0 flex-col gap-1">{children}</div>
      </div>
    </Block>
  )
}

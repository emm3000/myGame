import type { ReactElement } from 'react'
import type { ChromeCatalog } from '../copy/PlayerCopy'
import type { IconFrameProps } from '../design-system/icons/IconFrame'
import { LearnIcon } from '../design-system/icons/LearnIcon'
import { MeIcon } from '../design-system/icons/MeIcon'
import { TodayIcon } from '../design-system/icons/TodayIcon'
import { TownIcon } from '../design-system/icons/TownIcon'

export type Tab = 'today' | 'town' | 'learn' | 'me'

export interface TabFace {
  readonly root: '/' | '/town' | '/learn' | '/me'
  readonly nameOf: (catalog: ChromeCatalog) => string
  readonly Icon: (props: Pick<IconFrameProps, 'sizeClass'>) => ReactElement
}

export const tabsInOrder: ReadonlyArray<Tab> = ['today', 'town', 'learn', 'me']

export const tabFaces: Readonly<Record<Tab, TabFace>> = {
  today: { root: '/', nameOf: (catalog) => catalog.shellNavigationToday(), Icon: TodayIcon },
  town: { root: '/town', nameOf: (catalog) => catalog.shellNavigationTown(), Icon: TownIcon },
  learn: { root: '/learn', nameOf: (catalog) => catalog.shellNavigationLearn(), Icon: LearnIcon },
  me: { root: '/me', nameOf: (catalog) => catalog.shellNavigationMe(), Icon: MeIcon },
}

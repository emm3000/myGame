import type { TownState } from '../town/useTown'
import { type Tab, tabFaces, tabsInOrder } from './tabs'

export type ShellFrame =
  | { readonly kind: 'beforeToday' }
  | { readonly kind: 'task' }
  | { readonly kind: 'tabRoot'; readonly tab: Tab }
  | { readonly kind: 'place'; readonly tab: Tab }

const taskPath = /^\/(?:learn\/(?:lessons|check)|reviews|placement)(?:\/|$)/

const tabOver = (pathname: string): Tab =>
  tabsInOrder.find((tab) => tab !== 'today' && pathname.startsWith(`${tabFaces[tab].root}/`)) ??
  'today'

const comesBeforeToday = (town: TownState['kind']): boolean =>
  town === 'loading' || town === 'noTown'

export function shellFrameOf(pathname: string, town: TownState['kind']): ShellFrame {
  if (pathname === tabFaces.today.root && comesBeforeToday(town)) {
    return { kind: 'beforeToday' }
  }
  if (taskPath.test(pathname)) {
    return { kind: 'task' }
  }
  const rootTab = tabsInOrder.find((tab) => tabFaces[tab].root === pathname)
  return rootTab === undefined
    ? { kind: 'place', tab: tabOver(pathname) }
    : { kind: 'tabRoot', tab: rootTab }
}

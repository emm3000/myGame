import { leaveScreen } from '@/shell/screenVisit'

let screenAddress = window.location.pathname

export function onRouterTransitionStart(url: string): void {
  const nextAddress = new URL(url, window.location.href).pathname
  if (nextAddress === screenAddress) {
    return
  }
  screenAddress = nextAddress
  leaveScreen()
}

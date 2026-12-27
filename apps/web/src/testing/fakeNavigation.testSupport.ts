import { useSyncExternalStore } from 'react'
import { vi } from 'vitest'
import { onRouterTransitionStart } from '@/instrumentation-client'

const listeners = new Set<() => void>()

const onAddressChanged = (listener: () => void): (() => void) => {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

const tellListeners = (): void => {
  for (const listener of listeners) {
    listener()
  }
}

const pushInBrowser = window.history.pushState.bind(window.history)

window.history.pushState = (data, unused, address): void => {
  pushInBrowser(data, unused, address)
  tellListeners()
}

const traverse = (): void => {
  onRouterTransitionStart(window.location.href)
  tellListeners()
}

window.addEventListener('popstate', traverse)

export const goTo = (address: string): void => window.history.pushState(null, '', address)

const pushTo = (address: string): void => {
  onRouterTransitionStart(address)
  goTo(address)
}

const replaceWith = (address: string): void => {
  onRouterTransitionStart(address)
  window.history.replaceState(null, '', address)
  tellListeners()
}

export const fakeRouter = {
  refresh: vi.fn<() => void>(),
  push: vi.fn(pushTo),
  replace: vi.fn(replaceWith),
  prefetch: vi.fn<(address: string) => void>(),
}

export const useRouter = (): typeof fakeRouter => fakeRouter

export const redirect = (address: string): never => {
  throw new Error(`redirected to ${address}`)
}

export const usePathname = (): string =>
  useSyncExternalStore(onAddressChanged, () => window.location.pathname)

export const useSearchParams = (): URLSearchParams =>
  new URLSearchParams(useSyncExternalStore(onAddressChanged, () => window.location.search))

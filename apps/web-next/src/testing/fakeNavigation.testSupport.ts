import { useSyncExternalStore } from 'react'
import { vi } from 'vitest'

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

window.addEventListener('popstate', tellListeners)

export const goTo = (address: string): void => window.history.pushState(null, '', address)

export const fakeRouter = {
  refresh: vi.fn<() => void>(),
  push: vi.fn(goTo),
  prefetch: vi.fn<(address: string) => void>(),
}

export const useRouter = (): typeof fakeRouter => fakeRouter

export const redirect = (address: string): never => {
  throw new Error(`redirected to ${address}`)
}

export const notFoundFailure = new Error('not found')

export const notFound = (): never => {
  throw notFoundFailure
}

export const usePathname = (): string =>
  useSyncExternalStore(onAddressChanged, () => window.location.pathname)

export const useSearchParams = (): URLSearchParams =>
  new URLSearchParams(useSyncExternalStore(onAddressChanged, () => window.location.search))

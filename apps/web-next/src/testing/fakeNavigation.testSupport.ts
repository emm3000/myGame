import { useSyncExternalStore } from 'react'
import { vi } from 'vitest'

export const fakeRouter = { refresh: vi.fn<() => void>() }

export const useRouter = (): typeof fakeRouter => fakeRouter

export const redirect = (address: string): never => {
  throw new Error(`redirected to ${address}`)
}

let openAddress = '/'

const listeners = new Set<() => void>()

const onAddressChanged = (listener: () => void): (() => void) => {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

export const usePathname = (): string => useSyncExternalStore(onAddressChanged, () => openAddress)

export const goTo = (address: string): void => {
  openAddress = address
  for (const listener of listeners) {
    listener()
  }
}

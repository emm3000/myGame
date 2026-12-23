import { useSyncExternalStore } from 'react'
import type { Sounding } from './Sounding'

const isQuietOnServer = (): boolean => false

export function useSounding({ onChanged, isSounding }: Sounding): boolean {
  return useSyncExternalStore(onChanged, isSounding, isQuietOnServer)
}

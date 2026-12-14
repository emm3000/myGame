import { useEffect } from 'react'

const focusFloorMs = 1000

export function useRereadOnFocus(receivedAtMs: number | undefined, reread: () => void): void {
  useEffect(() => {
    const readOnFocus = (): void => {
      if (receivedAtMs !== undefined && Date.now() - receivedAtMs < focusFloorMs) {
        return
      }
      reread()
    }
    window.addEventListener('focus', readOnFocus)
    return () => window.removeEventListener('focus', readOnFocus)
  }, [receivedAtMs, reread])
}

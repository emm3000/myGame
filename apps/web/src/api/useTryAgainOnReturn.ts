import { useEffect } from 'react'

export function useTryAgainOnReturn(tryAgain: () => void): void {
  useEffect(() => {
    window.addEventListener('focus', tryAgain)
    return () => window.removeEventListener('focus', tryAgain)
  }, [tryAgain])
}

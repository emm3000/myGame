import { useEffect, useRef } from 'react'

const todayPath = '/'

export function useForgetAwayOnLeavingToday(pathname: string, forgetAway: () => void): void {
  const openPath = useRef(pathname)
  useEffect(() => {
    if (openPath.current === todayPath && pathname !== todayPath) {
      forgetAway()
    }
    openPath.current = pathname
  }, [pathname, forgetAway])
}

import { useContext, useEffect, useState } from 'react'
import { ServerIsAheadContext } from './ServerIsAheadContext'

export function useServerNow(): Date | undefined {
  const serverIsAheadMs = useContext(ServerIsAheadContext)
  const [now, setNow] = useState<Date>()

  useEffect(() => {
    if (serverIsAheadMs === undefined) {
      return undefined
    }
    const tick = (): void => setNow(new Date(Date.now() + serverIsAheadMs))
    tick()
    const everySecond = setInterval(tick, 1000)
    return () => clearInterval(everySecond)
  }, [serverIsAheadMs])

  return now
}

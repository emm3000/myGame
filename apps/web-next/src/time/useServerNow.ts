import { useEffect, useState } from 'react'

export function useServerNow(readAt: string): Date | undefined {
  const [now, setNow] = useState<Date>()

  useEffect(() => {
    const serverIsAheadMs = Date.parse(readAt) - Date.now()
    const tick = (): void => setNow(new Date(Date.now() + serverIsAheadMs))
    tick()
    const everySecond = setInterval(tick, 1000)
    return () => clearInterval(everySecond)
  }, [readAt])

  return now
}

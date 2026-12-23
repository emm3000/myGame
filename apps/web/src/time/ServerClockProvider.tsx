'use client'
import { type ReactElement, type ReactNode, useEffect, useState } from 'react'
import { ServerIsAheadContext } from './ServerIsAheadContext'

export interface ServerClockProviderProps {
  readonly readAt: string
  readonly children: ReactNode
}

export function ServerClockProvider({ readAt, children }: ServerClockProviderProps): ReactElement {
  const [serverIsAheadMs, setServerIsAheadMs] = useState<number>()

  useEffect(() => setServerIsAheadMs(Date.parse(readAt) - Date.now()), [readAt])

  return <ServerIsAheadContext value={serverIsAheadMs}>{children}</ServerIsAheadContext>
}

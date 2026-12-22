'use client'
import { type ReactElement, type ReactNode, useEffect, useState } from 'react'
import { useBrowserRecorder } from '@/voice/useBrowserRecorder'

export function DeleteTakesFirst({ children }: { readonly children: ReactNode }): ReactElement {
  const recorder = useBrowserRecorder()
  const [areDeleted, setAreDeleted] = useState(false)

  useEffect(() => {
    void recorder.deleteTakes().then(() => setAreDeleted(true))
  }, [recorder])

  return <>{areDeleted && children}</>
}

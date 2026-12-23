'use client'
import { useRouter } from 'next/navigation'
import { type ReactElement, type ReactNode, useEffect, useState } from 'react'
import { useBrowserRecorder } from '@/voice/useBrowserRecorder'

export function ForgetLastPlayer({ children }: { readonly children: ReactNode }): ReactElement {
  const router = useRouter()
  const recorder = useBrowserRecorder()
  const [areDeleted, setAreDeleted] = useState(false)

  useEffect(() => {
    router.refresh()
    void recorder.deleteTakes().then(() => setAreDeleted(true))
  }, [router, recorder])

  return <>{areDeleted && children}</>
}

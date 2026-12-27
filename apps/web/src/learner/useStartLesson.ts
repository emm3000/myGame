import { useRouter } from 'next/navigation'
import { type SendOutcome, startLesson } from '@/api/sendApi'
import { type Send, useSend } from '@/api/useSend'

export function useStartLesson(lessonId: string): Send {
  const router = useRouter()

  const startThenOpen = async (): Promise<SendOutcome> => {
    const outcome = await startLesson(lessonId)
    if (outcome.kind === 'accepted') {
      router.push(`/learn/lessons/${lessonId}`)
    }
    return outcome
  }

  return useSend(startThenOpen)
}

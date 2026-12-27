import { useRouter } from 'next/navigation'
import { type SendOutcome, startLesson } from '@/api/sendApi'
import { type Send, useSend } from '@/api/useSend'
import { currentVisit } from '@/shell/screenVisit'

export function useStartLesson(lessonId: string): Send {
  const router = useRouter()

  const startThenOpen = async (): Promise<SendOutcome> => {
    const visitAtPress = currentVisit()
    const outcome = await startLesson(lessonId)
    const hasStayed = currentVisit() === visitAtPress
    if (outcome.kind === 'accepted' && hasStayed) {
      router.push(`/learn/lessons/${lessonId}`)
    }
    return outcome
  }

  return useSend(startThenOpen)
}

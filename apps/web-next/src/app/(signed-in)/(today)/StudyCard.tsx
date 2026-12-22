import type { ReactElement } from 'react'
import { startLesson } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import { FormAlert } from '@/design-system/FormAlert'
import type { Label } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import { workingStateOf } from '@/design-system/workingStateOf'
import { StepCard } from './StepCard'

export interface StudyCardProps {
  readonly title: Label
  readonly lessonId: string
  readonly lessonNumber: number
}

export function StudyCard({ title, lessonId, lessonNumber }: StudyCardProps): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { isSending, outcome, send } = useSend(() => startLesson(lessonId))
  const sending = chrome((catalog) => catalog.shellSending())
  const isRefused = outcome?.kind === 'refused'
  const isAlreadyStudied = isRefused && outcome.refusal.kind === 'LessonAlreadyStudied'
  const refusalLine = fixedCopy((catalog) =>
    isAlreadyStudied ? catalog.refusalLessonAlreadyStudied() : catalog.refusalUnexpected(),
  )
  return (
    <StepCard
      title={title}
      line={chrome((catalog) => catalog.lessonsLessonTitle({ number: lessonNumber }))}
    >
      {isRefused && <FormAlert message={refusalLine} />}
      <Button type="button" tone="go" state={workingStateOf(isSending, sending)} onClick={send}>
        <LabelText
          label={chrome((catalog) => catalog.lessonsLessonStudy({ number: lessonNumber }))}
        />
      </Button>
    </StepCard>
  )
}

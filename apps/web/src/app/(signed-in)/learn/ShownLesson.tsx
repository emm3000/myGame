import { useRouter } from 'next/navigation'
import { type ReactElement, type Ref, useId } from 'react'
import { type SendOutcome, startLesson } from '@/api/sendApi'
import { useSend } from '@/api/useSend'
import { refusalLineOf } from '@/copy/refusalLineOf'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import { FormAlert } from '@/design-system/FormAlert'
import { focusTargetClass } from '@/design-system/focusTargetClass'
import { LabelText } from '@/design-system/LabelText'
import { workingStateOf } from '@/design-system/workingStateOf'
import type { Lesson } from '@/learner/Lesson'
import { LessonTransition } from './LessonTransition'

export interface ShownLessonProps {
  readonly lesson: Lesson
  readonly number: number
  readonly titleRef: Ref<HTMLHeadingElement>
}

export function ShownLesson({ lesson, number, titleRef }: ShownLessonProps): ReactElement {
  const titleId = useId()
  const router = useRouter()
  const { chrome, fixedCopy } = usePlayerCopy()

  const startThenOpen = async (): Promise<SendOutcome> => {
    const outcome = await startLesson(lesson.id)
    if (outcome.kind === 'accepted') {
      router.push(`/learn/lessons/${lesson.id}`)
    }
    return outcome
  }

  const { isSending, outcome, send } = useSend(startThenOpen)
  const sending = chrome((catalog) => catalog.shellSending())
  return (
    <LessonTransition lessonId={lesson.id}>
      <section
        aria-labelledby={titleId}
        className="flex flex-col gap-3 rounded-md bg-surface-raised p-5 font-sans text-ink"
      >
        <h2
          id={titleId}
          ref={titleRef}
          tabIndex={-1}
          className={`m-0 rounded-sm text-display ${focusTargetClass}`}
        >
          <LabelText label={chrome((catalog) => catalog.lessonsLessonTitle({ number }))} />
        </h2>
        <p lang="en" className="m-0 text-reading wrap-anywhere">
          {lesson.theme}
        </p>
        <p className="m-0 text-caption text-ink-muted">
          <LabelText
            label={chrome((catalog) => catalog.lessonsLessonWords({ count: lesson.words.length }))}
          />
        </p>
        <Button
          type="button"
          tone="goOutlined"
          state={workingStateOf(isSending, sending)}
          onClick={send}
        >
          <LabelText label={chrome((catalog) => catalog.lessonsLessonStudy({ number }))} />
        </Button>
        {outcome?.kind === 'refused' && (
          <FormAlert message={fixedCopy((catalog) => refusalLineOf(catalog, outcome.refusal))} />
        )}
      </section>
    </LessonTransition>
  )
}

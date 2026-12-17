import { type ReactElement, type Ref, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CardAction } from '../design-system/CardAction'
import { FormAlert } from '../design-system/FormAlert'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { LabelText } from '../design-system/LabelText'
import type { LessonStart } from '../learner/useLessonStart'
import { refusalLineOf } from '../refusals/refusalLineOf'
import type { LessonCardContent } from './lessonCardOf'

export interface ShownLessonProps {
  readonly card: LessonCardContent
  readonly lessonStart: LessonStart
  readonly titleRef: Ref<HTMLHeadingElement>
}

export function ShownLesson({ card, lessonStart, titleRef }: ShownLessonProps): ReactElement {
  const titleId = useId()
  const { chrome, fixedCopy } = usePlayerCopy()
  const { refused } = lessonStart
  return (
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
        <LabelText label={card.title} />
      </h2>
      <p lang="en" className="m-0 text-reading wrap-anywhere">
        {card.theme}
      </p>
      <p className="m-0 text-caption text-ink-muted">
        <LabelText label={card.wordsLine} />
      </p>
      <CardAction
        type="button"
        label={card.studyLabel}
        state={{ kind: 'affordable' }}
        isWaiting={lessonStart.isStarting}
        workingLine={chrome((catalog) => catalog.shellSending())}
        tone="goOutlined"
        onAction={() => lessonStart.start(card.lessonId)}
      />
      {refused?.lessonId === card.lessonId && (
        <FormAlert
          message={fixedCopy((catalog) => refusalLineOf(catalog, refused.refusal, refused.error))}
        />
      )}
    </section>
  )
}

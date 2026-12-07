import { type ReactElement, type Ref, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CardAction } from '../design-system/CardAction'
import { FormAlert } from '../design-system/FormAlert'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { LabelText } from '../design-system/LabelText'
import { WorkingDots } from '../design-system/WorkingDots'
import type { LiveTown } from '../town/liveTown'
import type { LessonCardContent } from './lessonCardOf'
import { lessonRefusalLineOf } from './lessonRefusalLineOf'
import type { SchoolLessons } from './useSchoolLessons'

export interface ShownLessonProps {
  readonly card: LessonCardContent
  readonly town: LiveTown
  readonly lessons: SchoolLessons
  readonly titleRef: Ref<HTMLHeadingElement>
}

export function ShownLesson({ card, town, lessons, titleRef }: ShownLessonProps): ReactElement {
  const titleId = useId()
  const { chrome, fixedCopy } = usePlayerCopy()
  const refused = lessons.startRefused?.subject === card.lessonId ? lessons.startRefused : undefined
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
        <LabelText label={card.detailLine} />
      </p>
      {card.state.kind === 'studying' && (
        <p className="m-0 flex items-center gap-2 text-label">
          <WorkingDots />
          <LabelText label={chrome((catalog) => catalog.schoolLessonStudying())} />
        </p>
      )}
      {card.state.kind === 'open' && (
        <CardAction
          type="button"
          label={card.studyLabel}
          state={card.state.action}
          isWaiting={lessons.isStarting}
          workingLine={chrome((catalog) => catalog.shellSending())}
          tone="goOutlined"
          onAction={() => lessons.start(card.lessonId)}
        />
      )}
      {refused !== undefined && (
        <FormAlert message={lessonRefusalLineOf(refused, town, fixedCopy)} />
      )}
    </section>
  )
}

import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { LessonsTitled } from './LessonsTitled'

export function NothingToRead(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <LessonsTitled>
      <div className="flex max-w-form flex-col gap-3 rounded-md bg-surface-raised p-5">
        <p className="m-0 font-sans text-body text-ink">
          <LabelText label={chrome((catalog) => catalog.lessonsLessonNothingToRead())} />
        </p>
        <ButtonLink tone="door" to="/learn">
          <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
        </ButtonLink>
      </div>
    </LessonsTitled>
  )
}

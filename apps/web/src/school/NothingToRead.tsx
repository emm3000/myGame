import type { ReactElement } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { ButtonLink } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import { SchoolTitled } from './SchoolTitled'

export function NothingToRead(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <SchoolTitled>
      <div className="flex max-w-form flex-col gap-3 rounded-md bg-surface-raised p-5">
        <p className="m-0 font-sans text-body text-ink">
          <LabelText label={chrome((catalog) => catalog.schoolLessonNothingToRead())} />
        </p>
        <ButtonLink tone="door" to="/learn">
          <LabelText label={chrome((catalog) => catalog.schoolGoToLessons())} />
        </ButtonLink>
      </div>
    </SchoolTitled>
  )
}

'use client'
import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { ButtonLink } from '@/design-system/ButtonLink'
import { LabelText } from '@/design-system/LabelText'
import { LearnTitled } from './LearnTitled'

export default function NothingToRead(): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <LearnTitled>
      <div className="flex max-w-form flex-col gap-3 rounded-md bg-surface-raised p-5">
        <p className="m-0 font-sans text-body text-ink">
          <LabelText label={chrome((catalog) => catalog.lessonsLessonNothingToRead())} />
        </p>
        <ButtonLink tone="door" href="/learn">
          <LabelText label={chrome((catalog) => catalog.lessonsGoToLessons())} />
        </ButtonLink>
      </div>
    </LearnTitled>
  )
}

import type { ReactElement } from 'react'
import type { SendOutcome } from '@/api/sendApi'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { FormAlert } from '@/design-system/FormAlert'

export interface StudyRefusedProps {
  readonly outcome: SendOutcome | undefined
}

export function StudyRefused({ outcome }: StudyRefusedProps): ReactElement | null {
  const { fixedCopy } = usePlayerCopy()
  if (outcome?.kind !== 'refused') {
    return null
  }
  const isAlreadyStudied = outcome.refusal.kind === 'LessonAlreadyStudied'
  return (
    <FormAlert
      message={fixedCopy((catalog) =>
        isAlreadyStudied ? catalog.refusalLessonAlreadyStudied() : catalog.refusalUnexpected(),
      )}
    />
  )
}

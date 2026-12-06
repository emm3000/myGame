import type { ReactElement } from 'react'
import { ButtonLink, type LinkTone } from '../design-system/ButtonLink'
import { LabelText } from '../design-system/LabelText'
import type { NextStepAction } from './nextStepCardOf'

export interface NextStepLinkProps {
  readonly action: NextStepAction
  readonly tone: LinkTone
}

export function NextStepLink({ action, tone }: NextStepLinkProps): ReactElement {
  if (action.to === '/learn/lessons/$lessonId') {
    return (
      <ButtonLink to={action.to} params={{ lessonId: action.lessonId }} tone={tone}>
        <LabelText label={action.label} />
      </ButtonLink>
    )
  }
  return (
    <ButtonLink to={action.to} tone={tone}>
      <LabelText label={action.label} />
    </ButtonLink>
  )
}

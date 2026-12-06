import type { ReactElement } from 'react'
import { Button } from './Button'
import type { ButtonState, HeldReason } from './ButtonState'
import type { ActionTone } from './buttonClassOf'
import type { Label } from './Label'
import { LabelText } from './LabelText'

export type CardActionState =
  | { readonly kind: 'affordable' }
  | ({ readonly kind: 'blocked' } & HeldReason)
  | { readonly kind: 'invalidEntry'; readonly reason: Label }

export interface CardActionProps {
  readonly type: 'button' | 'submit'
  readonly label: Label
  readonly state: CardActionState
  readonly isWaiting: boolean
  readonly workingLine: Label
  readonly tone: ActionTone
  readonly announcesReason?: boolean
  readonly onAction?: (() => void) | undefined
}

const buttonStateOf = ({
  state,
  isWaiting,
  workingLine,
}: Pick<CardActionProps, 'state' | 'isWaiting' | 'workingLine'>): ButtonState => {
  if (state.kind === 'invalidEntry') {
    return { kind: 'blocked', reason: state.reason }
  }
  if (isWaiting) {
    return { kind: 'working', line: workingLine }
  }
  return state.kind === 'blocked' ? { ...state, kind: 'marked' } : { kind: 'can' }
}

export function CardAction(props: CardActionProps): ReactElement {
  return (
    <Button
      type={props.type}
      tone={props.tone}
      state={buttonStateOf(props)}
      announcesReason={props.announcesReason === true}
      onClick={props.onAction}
    >
      <LabelText label={props.label} />
    </Button>
  )
}

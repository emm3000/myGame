import { type MouseEvent, type ReactElement, type ReactNode, useId } from 'react'
import { ButtonFace } from './ButtonFace'
import type { ButtonState, OpenState } from './ButtonState'
import { type ActionTone, type ButtonTone, buttonClassOf, type PlainTone } from './buttonClassOf'
import { HeldReasonLine } from './HeldReasonLine'
import type { Label } from './Label'
import { spokenLanguageOf } from './spokenLanguageOf'
import { spokenLineOf } from './spokenLineOf'

interface ButtonCommonProps {
  readonly children: ReactNode
  readonly type: 'button' | 'submit'
  readonly accessibleName?: Label
  readonly isExpanded?: boolean
  readonly controls?: string | undefined
  readonly onClick?: (() => void) | undefined
}

interface ActionButtonProps extends ButtonCommonProps {
  readonly tone: ActionTone
  readonly state?: ButtonState
  readonly announcesReason?: boolean
}

interface LinkButtonProps extends ButtonCommonProps {
  readonly tone: 'link'
  readonly state?: OpenState
}

interface PlainButtonProps extends ButtonCommonProps {
  readonly tone: PlainTone
}

export type ButtonProps = ActionButtonProps | LinkButtonProps | PlainButtonProps

type StatedButtonProps = ActionButtonProps | LinkButtonProps

const plainTones: ReadonlySet<ButtonTone> = new Set<PlainTone>([
  'readingWord',
  'sunkenReadingWord',
  'blockWord',
])

const isPlain = (props: ButtonProps): props is PlainButtonProps => plainTones.has(props.tone)

const describedIdOf = (
  state: ButtonState,
  workingLineId: string,
  reasonId: string,
): string | undefined => {
  if (state.kind === 'working') {
    return workingLineId
  }
  return state.kind === 'can' ? undefined : reasonId
}

const isWithheld = ({ kind }: ButtonState): boolean => kind === 'blocked' || kind === 'working'

function ButtonElement({
  button,
  state,
  describedBy,
  children,
}: {
  readonly button: ButtonProps
  readonly state: ButtonState
  readonly describedBy?: string | undefined
  readonly children: ReactNode
}): ReactElement {
  const { accessibleName } = button
  const press = (event: MouseEvent<HTMLButtonElement>): void => {
    if (isWithheld(state)) {
      event.preventDefault()
      return
    }
    button.onClick?.()
  }
  return (
    <button
      type={button.type}
      aria-disabled={isWithheld(state) ? true : undefined}
      aria-busy={state.kind === 'working' ? true : undefined}
      aria-label={accessibleName === undefined ? undefined : spokenLineOf(accessibleName)}
      lang={accessibleName === undefined ? undefined : spokenLanguageOf(accessibleName)}
      aria-describedby={describedBy}
      aria-expanded={button.isExpanded}
      aria-controls={button.controls}
      onClick={press}
      data-tone={button.tone}
      className={buttonClassOf(button.tone, state.kind)}
    >
      {children}
    </button>
  )
}

function StatedButton({ button }: { readonly button: StatedButtonProps }): ReactElement {
  const workingLineId = useId()
  const reasonId = useId()
  const state = button.state ?? { kind: 'can' }
  return (
    <span className="inline-flex flex-col gap-2">
      <ButtonElement
        button={button}
        state={state}
        describedBy={describedIdOf(state, workingLineId, reasonId)}
      >
        <ButtonFace state={state} workingLineId={workingLineId}>
          {button.children}
        </ButtonFace>
      </ButtonElement>
      <HeldReasonLine
        id={reasonId}
        state={state}
        announcesReason={button.tone !== 'link' && button.announcesReason === true}
      />
    </span>
  )
}

export function Button(props: ButtonProps): ReactElement {
  if (!isPlain(props)) {
    return <StatedButton button={props} />
  }
  return (
    <ButtonElement button={props} state={{ kind: 'can' }}>
      {props.children}
    </ButtonElement>
  )
}

import type { HoldoutCheckRequest } from '@mygame/contracts'
import { type ReactElement, type ReactNode, type RefCallback, useId } from 'react'
import type { FixedCopyCatalog } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { ButtonLink } from '../design-system/ButtonLink'
import { ChoiceWalk } from '../design-system/ChoiceWalk'
import { FormAlert } from '../design-system/FormAlert'
import { focusTargetClass } from '../design-system/focusTargetClass'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import {
  type OfferedActionLines,
  offeredActionStateOf,
} from '../design-system/offeredActionStateOf'
import { ReadFailed } from '../design-system/ReadFailed'
import { type StepFocus, useStepFocus } from '../focus/useStepFocus'
import type { HoldoutCheckAlert, HoldoutCheckHandle, HoldoutCheckView } from './useHoldoutCheck'

type AskingView = Extract<HoldoutCheckView, { readonly kind: 'asking' }>

const alertLines: Readonly<Record<HoldoutCheckAlert, (catalog: FixedCopyCatalog) => string>> = {
  notOpen: (catalog) => catalog.holdoutCheckRefused(),
  invalidAnswers: (catalog) => catalog.holdoutCheckRefusalInvalid(),
  unreachable: (catalog) => catalog.refusalUnexpected(),
}

export function HoldoutCheckTitled({ children }: { readonly children: ReactNode }): ReactElement {
  const titleId = useId()
  const { fixedCopy } = usePlayerCopy()
  return (
    <section aria-labelledby={titleId} className="flex max-w-form flex-col gap-6">
      <h1 id={titleId} className="m-0 font-sans text-display text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.holdoutCheckTitle())} />
      </h1>
      {children}
    </section>
  )
}

function CheckAlert({
  alert,
}: {
  readonly alert: HoldoutCheckAlert | undefined
}): ReactElement | null {
  const { fixedCopy } = usePlayerCopy()
  return alert === undefined ? null : <FormAlert message={fixedCopy(alertLines[alert])} />
}

function CheckDue({
  due,
  handle,
}: {
  readonly due: HoldoutCheckRequest
  readonly handle: HoldoutCheckHandle
}): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const lines: OfferedActionLines = {
    sending: fixedCopy((catalog) => catalog.placementSending()),
    waitForOther: fixedCopy((catalog) => catalog.placementWaitForOther()),
  }
  return (
    <div className="flex flex-col gap-4 font-sans">
      <p className="m-0 text-body text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.holdoutCheckDueLine(due))} />
      </p>
      <p className="m-0 text-body text-ink-muted">
        <LabelText label={fixedCopy((catalog) => catalog.holdoutCheckSkipLine())} />
      </p>
      <CheckAlert alert={handle.alert} />
      <Button
        type="button"
        tone="go"
        state={offeredActionStateOf('begin', handle.waiting, lines)}
        onClick={handle.begin}
      >
        <LabelText label={fixedCopy((catalog) => catalog.holdoutCheckStart())} />
      </Button>
      <Button
        type="button"
        tone="outlined"
        state={offeredActionStateOf('skip', handle.waiting, lines)}
        onClick={handle.skip}
      >
        <LabelText label={fixedCopy((catalog) => catalog.holdoutCheckSkip())} />
      </Button>
    </div>
  )
}

function CheckAsking({
  asking,
  handle,
  step,
}: {
  readonly asking: AskingView
  readonly handle: HoldoutCheckHandle
  readonly step: StepFocus
}): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const prompt = fixedCopy((catalog) => catalog.placementPrompt())
  return (
    <div className="flex flex-col gap-4">
      <ChoiceWalk
        items={asking.check.items}
        lines={{
          heading: fixedCopy((catalog) => catalog.placementBand({ band: asking.check.band })),
          prompt,
          next: fixedCopy((catalog) => catalog.placementNext()),
          choose: fixedCopy((catalog) => catalog.placementChoose()),
          send: fixedCopy((catalog) => catalog.holdoutCheckSend()),
          sending: fixedCopy((catalog) => catalog.placementSending()),
          progressOf: (number, total) =>
            fixedCopy((catalog) => catalog.placementProgress({ number, total })),
        }}
        choiceLanguage={prompt.language}
        word={step}
        isSending={handle.waiting === 'answers'}
        onSend={(answers) => handle.send({ answers: [...answers] })}
      />
      <CheckAlert alert={handle.alert} />
    </div>
  )
}

function CheckEnd({
  line,
  lineRef,
}: {
  readonly line: Label
  readonly lineRef: RefCallback<HTMLElement>
}): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <div className="flex flex-col gap-4">
      <p
        ref={lineRef}
        role="status"
        tabIndex={-1}
        className={`m-0 font-sans text-body text-ink ${focusTargetClass}`}
      >
        <LabelText label={line} />
      </p>
      <ButtonLink tone="door" to="/learn">
        <LabelText label={chrome((catalog) => catalog.schoolGoToLessons())} />
      </ButtonLink>
    </div>
  )
}

function CheckRead({
  handle,
  view,
  step,
}: {
  readonly handle: HoldoutCheckHandle
  readonly view: Exclude<HoldoutCheckView, { readonly kind: 'loading' }>
  readonly step: StepFocus
}): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  switch (view.kind) {
    case 'failed':
      return (
        <ReadFailed
          message={fixedCopy((catalog) => catalog.holdoutCheckFailed())}
          retryLabel={fixedCopy((catalog) => catalog.placementRetry())}
          onRetry={handle.reread}
        />
      )
    case 'notOpen':
      return (
        <CheckEnd line={fixedCopy((catalog) => catalog.holdoutCheckRefused())} lineRef={step.ref} />
      )
    case 'due':
      return <CheckDue due={view.check} handle={handle} />
    case 'asking':
      return <CheckAsking asking={view} handle={handle} step={step} />
    case 'done':
      return (
        <CheckEnd line={fixedCopy((catalog) => catalog.holdoutCheckDone())} lineRef={step.ref} />
      )
    case 'skipped':
      return (
        <CheckEnd line={fixedCopy((catalog) => catalog.holdoutCheckSkipped())} lineRef={step.ref} />
      )
    default: {
      const unreachable: never = view
      return unreachable
    }
  }
}

export function HoldoutCheckScreen({
  handle,
}: {
  readonly handle: HoldoutCheckHandle
}): ReactElement | null {
  const { view } = handle
  const step = useStepFocus(view.kind === 'loading' ? undefined : view.kind)
  if (view.kind === 'loading') {
    return null
  }
  return (
    <HoldoutCheckTitled>
      <CheckRead handle={handle} view={view} step={step} />
    </HoldoutCheckTitled>
  )
}

import { type ReactElement, type ReactNode, type Ref, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { CardAction } from '../design-system/CardAction'
import { CountdownLine } from '../design-system/CountdownLine'
import { FormAlert } from '../design-system/FormAlert'
import { blockFocusTargetClass, focusTargetClass } from '../design-system/focusTargetClass'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import type { LessonStart } from '../learner/useLessonStart'
import { refusalLineOf } from '../refusals/refusalLineOf'
import { NextStepLink } from '../town/NextStepLink'
import { Achievement } from './Achievement'
import type { TodayCard } from './todayCardOf'

type CardOf<Kind extends TodayCard['kind']> = Extract<TodayCard, { readonly kind: Kind }>

export interface FirstCardProps {
  readonly card: TodayCard
  readonly eyebrow: Label
  readonly eyebrowRef: Ref<HTMLHeadingElement>
  readonly lessonStart: LessonStart
}

interface EyebrowProps extends Pick<FirstCardProps, 'eyebrow' | 'eyebrowRef'> {
  readonly id: string
  readonly toneClass: string
}

function Eyebrow({ id, eyebrow, eyebrowRef, toneClass }: EyebrowProps): ReactElement {
  return (
    <h2 id={id} ref={eyebrowRef} tabIndex={-1} className={`m-0 text-meta ${toneClass}`}>
      <LabelText label={eyebrow} />
    </h2>
  )
}

function CardLine({ line }: { readonly line: Label }): ReactElement {
  return (
    <p className="m-0 text-title wrap-anywhere">
      <LabelText label={line} />
    </p>
  )
}

function StudyGo({
  card,
  lessonStart,
}: Pick<FirstCardProps, 'lessonStart'> & { readonly card: CardOf<'study'> }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { refused } = lessonStart
  return (
    <>
      {refused?.lessonId === card.lessonId && (
        <FormAlert
          message={fixedCopy((catalog) => refusalLineOf(catalog, refused.refusal, refused.error))}
        />
      )}
      <CardAction
        type="button"
        tone="go"
        label={card.go}
        state={{ kind: 'affordable' }}
        isWaiting={lessonStart.isStarting}
        workingLine={chrome((catalog) => catalog.shellSending())}
        onAction={() => lessonStart.start(card.lessonId)}
      />
    </>
  )
}

function PaperContent({
  card,
  lessonStart,
}: Pick<FirstCardProps, 'lessonStart'> & {
  readonly card: Exclude<TodayCard, CardOf<'caughtUp'>>
}): ReactNode {
  switch (card.kind) {
    case 'study':
      return (
        <>
          <CardLine line={card.line} />
          <StudyGo card={card} lessonStart={lessonStart} />
        </>
      )
    case 'reviews':
      return (
        <>
          <CardLine line={card.line} />
          <NextStepLink action={card.action} tone="go" />
        </>
      )
    default: {
      const unreachable: never = card
      return unreachable
    }
  }
}

function CaughtUpCard({
  card: { line, nextReview },
  ...eyebrow
}: Pick<FirstCardProps, 'eyebrow' | 'eyebrowRef'> & {
  readonly card: CardOf<'caughtUp'>
}): ReactElement {
  const eyebrowId = useId()
  return (
    <Achievement labelledBy={eyebrowId}>
      <Eyebrow
        {...eyebrow}
        id={eyebrowId}
        toneClass={`text-on-block-muted ${blockFocusTargetClass}`}
      />
      <CardLine line={line} />
      {nextReview !== undefined && <CountdownLine {...nextReview} ground="block" />}
    </Achievement>
  )
}

export function FirstCard({
  card,
  eyebrow,
  eyebrowRef,
  lessonStart,
}: FirstCardProps): ReactElement {
  const eyebrowId = useId()
  if (card.kind === 'caughtUp') {
    return <CaughtUpCard card={card} eyebrow={eyebrow} eyebrowRef={eyebrowRef} />
  }
  return (
    <section
      aria-labelledby={eyebrowId}
      className="flex flex-col gap-3 rounded-lg bg-surface-raised p-5 font-sans text-ink"
    >
      <Eyebrow
        id={eyebrowId}
        eyebrow={eyebrow}
        eyebrowRef={eyebrowRef}
        toneClass={`text-ink-muted ${focusTargetClass}`}
      />
      <PaperContent card={card} lessonStart={lessonStart} />
    </section>
  )
}

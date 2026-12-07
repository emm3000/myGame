import { type ReactElement, type ReactNode, type Ref, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Block } from '../design-system/Block'
import { CardAction } from '../design-system/CardAction'
import { CountdownLine, type SlotCountdown } from '../design-system/CountdownLine'
import { FormAlert } from '../design-system/FormAlert'
import { blockFocusTargetClass, focusTargetClass } from '../design-system/focusTargetClass'
import { SealIcon } from '../design-system/icons/SealIcon'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { WorkingDots } from '../design-system/WorkingDots'
import { HoldoutCheckLink } from '../school/HoldoutCheckLink'
import { lessonRefusalLineOf } from '../school/lessonRefusalLineOf'
import type { SchoolLessons } from '../school/useSchoolLessons'
import type { LiveTown } from '../town/liveTown'
import { NextStepLink } from '../town/NextStepLink'
import type { TodayCard } from './todayCardOf'

type CardOf<Kind extends TodayCard['kind']> = Extract<TodayCard, { readonly kind: Kind }>

export interface FirstCardProps {
  readonly card: TodayCard
  readonly eyebrow: Label
  readonly eyebrowRef: Ref<HTMLHeadingElement>
  readonly town: LiveTown
  readonly lessons: SchoolLessons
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

function RunningLine({ words, time }: SlotCountdown): ReactElement {
  return (
    <span role="timer" className="flex flex-wrap items-center gap-x-2 gap-y-1 text-title">
      <WorkingDots />
      <span>
        <LabelText label={words} />
      </span>
      <span className="tabular-nums">
        <LabelText label={time} />
      </span>
    </span>
  )
}

function StudyGo({
  card,
  town,
  lessons,
}: Pick<FirstCardProps, 'town' | 'lessons'> & { readonly card: CardOf<'study'> }): ReactElement {
  const { chrome, fixedCopy } = usePlayerCopy()
  const { startRefused } = lessons
  return (
    <>
      {startRefused?.subject === card.lessonId && (
        <FormAlert message={lessonRefusalLineOf(startRefused, town, fixedCopy)} />
      )}
      <CardAction
        type="button"
        tone="go"
        label={card.go}
        state={{ kind: 'affordable' }}
        isWaiting={lessons.isStarting}
        workingLine={chrome((catalog) => catalog.shellSending())}
        onAction={() => lessons.start(card.lessonId)}
      />
    </>
  )
}

function PaperContent({
  card,
  town,
  lessons,
}: Pick<FirstCardProps, 'town' | 'lessons'> & {
  readonly card: Exclude<TodayCard, CardOf<'caughtUp'>>
}): ReactNode {
  switch (card.kind) {
    case 'study':
      return (
        <>
          <CardLine line={card.line} />
          <StudyGo card={card} town={town} lessons={lessons} />
        </>
      )
    case 'reviews':
      return (
        <>
          <CardLine line={card.line} />
          <NextStepLink action={card.action} tone="go" />
        </>
      )
    case 'check':
      return (
        <>
          <CardLine line={card.line} />
          <HoldoutCheckLink step={card.step} />
        </>
      )
    case 'lessonRunning':
      return (
        <>
          <RunningLine {...card.countdown} />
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
    <Block hue="peach" labelledBy={eyebrowId}>
      <div className="flex gap-3">
        <SealIcon />
        <div className="flex min-w-0 flex-col gap-1">
          <Eyebrow
            {...eyebrow}
            id={eyebrowId}
            toneClass={`text-on-block-muted ${blockFocusTargetClass}`}
          />
          <CardLine line={line} />
          {nextReview !== undefined && <CountdownLine {...nextReview} ground="block" />}
        </div>
      </div>
    </Block>
  )
}

export function FirstCard({
  card,
  eyebrow,
  eyebrowRef,
  town,
  lessons,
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
      <PaperContent card={card} town={town} lessons={lessons} />
    </section>
  )
}

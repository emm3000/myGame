import { type ReactElement, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { NavRow } from '../design-system/NavRow'
import { rowLayoutClass } from '../design-system/rowLayoutClass'
import { spokenLineOf } from '../design-system/spokenLineOf'
import { LessonPath } from './LessonPath'
import type { LessonCardContent } from './lessonCardOf'

function RowTitle({
  title,
  isStudied,
}: {
  readonly title: Label
  readonly isStudied: boolean
}): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <span className="flex flex-wrap items-baseline gap-x-3">
      <span className="font-sans text-title text-ink">
        <LabelText label={title} />
      </span>
      {isStudied && (
        <span className="font-sans text-caption text-ink-muted">
          <LabelText label={chrome((catalog) => catalog.lessonsLessonStudied())} />
        </span>
      )}
    </span>
  )
}

function RowContent({ card }: { readonly card: LessonCardContent }): ReactElement {
  return (
    <>
      <RowTitle title={card.title} isStudied={card.isStudied} />
      <span lang="en" className="font-sans text-body text-ink wrap-anywhere">
        {card.theme}
      </span>
      <span className="font-sans text-caption text-ink-muted">
        <LabelText label={card.wordsLine} />
      </span>
    </>
  )
}

const rowItemClass = 'flex flex-col gap-2 border-line border-t pb-3 first:border-t-0'

function LessonRow({ card }: { readonly card: LessonCardContent }): ReactElement {
  return (
    <li aria-label={spokenLineOf(card.title)} className={rowItemClass}>
      {!card.isStudied ? (
        <NavRow to="/learn" search={{ lesson: card.lessonId }}>
          <RowContent card={card} />
        </NavRow>
      ) : (
        <div className={rowLayoutClass}>
          <RowContent card={card} />
        </div>
      )}
      <LessonPath standings={card.standings} />
    </li>
  )
}

export interface LessonRowsProps {
  readonly cards: ReadonlyArray<LessonCardContent>
}

export function LessonRows({ cards }: LessonRowsProps): ReactElement | null {
  const titleId = useId()
  const { chrome } = usePlayerCopy()
  if (cards.length === 0) {
    return null
  }
  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-1">
      <h2 id={titleId} className="m-0 font-sans text-heading text-ink">
        <LabelText label={chrome((catalog) => catalog.lessonsLessons())} />
      </h2>
      <ul className="m-0 flex list-none flex-col p-0">
        {cards.map((card) => (
          <LessonRow key={card.lessonId} card={card} />
        ))}
      </ul>
    </section>
  )
}

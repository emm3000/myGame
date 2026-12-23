import type { ReactElement } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import type { Address } from '@/design-system/Address'
import { LabelText } from '@/design-system/LabelText'
import { NavRow } from '@/design-system/NavRow'
import { rowLayoutClass } from '@/design-system/rowLayoutClass'
import { spokenLineOf } from '@/design-system/spokenLineOf'
import type { Lesson } from '@/learner/Lesson'
import { LessonPath } from '@/learner/LessonPath'

export interface LessonRowProps {
  readonly lesson: Lesson
  readonly number: number
}

function LessonLines({ lesson, number }: LessonRowProps): ReactElement {
  const { chrome } = usePlayerCopy()
  return (
    <>
      <span className="flex flex-wrap items-baseline gap-x-3">
        <span className="font-sans text-title text-ink">
          <LabelText label={chrome((catalog) => catalog.lessonsLessonTitle({ number }))} />
        </span>
        {lesson.isStudied && (
          <span className="font-sans text-caption text-ink-muted">
            <LabelText label={chrome((catalog) => catalog.lessonsLessonStudied())} />
          </span>
        )}
      </span>
      <span lang="en" className="font-sans text-body text-ink wrap-anywhere">
        {lesson.theme}
      </span>
      <span className="font-sans text-caption text-ink-muted">
        <LabelText
          label={chrome((catalog) => catalog.lessonsLessonWords({ count: lesson.words.length }))}
        />
      </span>
    </>
  )
}

export function LessonRow({ lesson, number }: LessonRowProps): ReactElement {
  const { chrome } = usePlayerCopy()
  const title = chrome((catalog) => catalog.lessonsLessonTitle({ number }))
  const address: Address = `/learn?lesson=${lesson.id}`

  const showWithNoRead = (navigation: { readonly preventDefault: () => void }): void => {
    navigation.preventDefault()
    window.history.pushState(null, '', address)
  }

  return (
    <li
      aria-label={spokenLineOf(title)}
      className="flex flex-col gap-2 border-line border-t pb-3 first:border-t-0"
    >
      {lesson.isStudied ? (
        <div className={rowLayoutClass}>
          <LessonLines lesson={lesson} number={number} />
        </div>
      ) : (
        <NavRow href={address} prefetch={false} onNavigate={showWithNoRead}>
          <LessonLines lesson={lesson} number={number} />
        </NavRow>
      )}
      <LessonPath words={lesson.words} />
    </li>
  )
}

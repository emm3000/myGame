import { type ReactElement, type Ref, useId } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { Button } from '../design-system/Button'
import { focusTargetClass } from '../design-system/focusTargetClass'
import { CheckIcon } from '../design-system/icons/CheckIcon'
import { CrossIcon } from '../design-system/icons/CrossIcon'
import { LabelText } from '../design-system/LabelText'
import type { LessonNumberOf } from './LessonNumberOf'
import type { GivenAnswer } from './useReview'

type RetainedLesson = NonNullable<
  Extract<GivenAnswer['verdict'], { readonly kind: 'correct' }>['retainedLesson']
>

export interface RatedVerdictLinesProps {
  readonly answered: GivenAnswer
  readonly answerLang: 'en' | 'es'
  readonly rightAnswer: string
  readonly verdictRef: Ref<HTMLElement>
  readonly onNext: () => void
  readonly lessonNumberOf: LessonNumberOf
}

function WrongLines({
  answered,
  answerLang,
  rightAnswer,
}: Pick<RatedVerdictLinesProps, 'answered' | 'answerLang' | 'rightAnswer'>): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <>
      <p className="m-0 font-sans text-body text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.reviewYourAnswer())} />{' '}
        <span lang={answerLang}>{answered.given}</span>
      </p>
      <p className="m-0 font-sans text-body text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.reviewRightAnswer())} />{' '}
        <b lang={answerLang} className="font-bold">
          {rightAnswer}
        </b>
      </p>
      <p className="m-0 font-sans text-caption text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.reviewComesBack())} />
      </p>
    </>
  )
}

function RetainedLessonLine({
  lessonNumber,
  words,
}: {
  readonly lessonNumber: number | undefined
  readonly words: ReadonlyArray<string>
}): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const label = fixedCopy((catalog) =>
    lessonNumber === undefined
      ? catalog.reviewThisLessonRetained()
      : catalog.reviewLessonRetained({ number: lessonNumber }),
  )
  return (
    <p className="m-0 font-sans text-body text-ink">
      <LabelText label={label} /> <span lang="en">{words.join(', ')}</span>
    </p>
  )
}

const retainedLessonOf = ({ verdict }: GivenAnswer): RetainedLesson | null =>
  verdict.kind === 'correct' ? verdict.retainedLesson : null

export function RatedVerdictLines({
  answered,
  answerLang,
  rightAnswer,
  verdictRef,
  onNext,
  lessonNumberOf,
}: RatedVerdictLinesProps): ReactElement {
  const lineId = useId()
  const { fixedCopy } = usePlayerCopy()
  const isCorrect = answered.verdict.kind === 'correct'
  const retainedLesson = retainedLessonOf(answered)
  return (
    <div className="flex flex-col gap-3">
      <section
        ref={verdictRef}
        aria-labelledby={lineId}
        tabIndex={-1}
        className={`flex flex-col gap-2 rounded-md ${focusTargetClass}`}
      >
        <div className="flex items-center gap-2 text-ink">
          {isCorrect ? <CheckIcon sizeClass="size-icon" /> : <CrossIcon sizeClass="size-icon" />}
          <p id={lineId} className="m-0 font-sans text-title text-ink">
            <LabelText
              label={fixedCopy((catalog) =>
                isCorrect ? catalog.reviewCorrect() : catalog.reviewWrong(),
              )}
            />
          </p>
        </div>
        {!isCorrect && (
          <WrongLines answered={answered} answerLang={answerLang} rightAnswer={rightAnswer} />
        )}
        {retainedLesson !== null && (
          <RetainedLessonLine
            lessonNumber={lessonNumberOf(retainedLesson.lessonId)}
            words={retainedLesson.words}
          />
        )}
      </section>
      <Button type="button" tone="go" onClick={onNext}>
        <LabelText label={fixedCopy((catalog) => catalog.reviewNext())} />
      </Button>
    </div>
  )
}

import { type ReactElement, useEffect, useId } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { Button } from '@/design-system/Button'
import { focusTargetClass } from '@/design-system/focusTargetClass'
import { CheckIcon } from '@/design-system/icons/CheckIcon'
import { CrossIcon } from '@/design-system/icons/CrossIcon'
import type { LineLanguage } from '@/design-system/Label'
import { LabelText } from '@/design-system/LabelText'
import { useFocusTarget } from '@/design-system/useFocusTarget'
import { workingStateOf } from '@/design-system/workingStateOf'
import type { Lesson } from '@/learner/Lesson'
import { LessonLearned } from './LessonLearned'
import type { Answer, RatedVerdict } from './useAnswer'
import type { ReviewWalk } from './useReviewWalk'

export interface ReviewVerdictProps {
  readonly verdict: RatedVerdict
  readonly answer: Answer
  readonly rightAnswer: string
  readonly answerLanguage: LineLanguage
  readonly walk: ReviewWalk
  readonly lessons: ReadonlyArray<Lesson>
}

function WrongAnswer({
  answer,
  rightAnswer,
  answerLanguage,
}: Pick<ReviewVerdictProps, 'answer' | 'rightAnswer' | 'answerLanguage'>): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  return (
    <>
      <p className="m-0 font-sans text-body text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.reviewYourAnswer())} />{' '}
        <span lang={answerLanguage}>{answer.given}</span>
      </p>
      <p className="m-0 font-sans text-body text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.reviewRightAnswer())} />{' '}
        <b lang={answerLanguage} className="font-bold">
          {rightAnswer}
        </b>
      </p>
      <p className="m-0 font-sans text-caption text-ink">
        <LabelText label={fixedCopy((catalog) => catalog.reviewComesBack())} />
      </p>
    </>
  )
}

export function ReviewVerdict(props: ReviewVerdictProps): ReactElement {
  const { verdict, answer, walk, lessons } = props
  const lineId = useId()
  const { chrome, fixedCopy } = usePlayerCopy()
  const { ref, focus } = useFocusTarget<HTMLElement>()
  useEffect(() => focus(), [focus])
  const isRight = verdict.kind === 'correct'
  const Icon = isRight ? CheckIcon : CrossIcon
  const line = fixedCopy((catalog) => (isRight ? catalog.reviewCorrect() : catalog.reviewWrong()))
  const isWaitingForNext = answer.isSending && !walk.hasNext
  const reading = chrome((catalog) => catalog.reviewLoading())
  return (
    <div className="flex flex-col gap-3">
      <section
        ref={ref}
        aria-labelledby={lineId}
        tabIndex={-1}
        className={`flex flex-col gap-2 rounded-md ${focusTargetClass}`}
      >
        <div className="flex items-center gap-2 text-ink">
          <Icon sizeClass="size-icon" />
          <p id={lineId} className="m-0 font-sans text-title text-ink">
            <LabelText label={line} />
          </p>
        </div>
        {!isRight && <WrongAnswer {...props} />}
        {isRight && verdict.retainedLesson !== null && (
          <LessonLearned learned={verdict.retainedLesson} lessons={lessons} />
        )}
      </section>
      <Button
        type="button"
        tone="go"
        state={workingStateOf(isWaitingForNext, reading)}
        onClick={() => walk.goToNext(isRight)}
      >
        <LabelText label={fixedCopy((catalog) => catalog.reviewNext())} />
      </Button>
    </div>
  )
}

import type { DueReview } from '@mygame/contracts'
import type { FormEvent, ReactElement, Ref } from 'react'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { LabelText } from '../design-system/LabelText'
import { CheckAction } from './CheckAction'
import { frameTextOf } from './frameTextOf'
import type { LessonNumberOf } from './LessonNumberOf'
import { RatedVerdictLines } from './RatedVerdictLines'
import { ReviewBlock } from './ReviewBlock'
import type { ReviewHandle } from './useReview'

type Recognition = Extract<DueReview, { readonly mode: 'recognition' }>

export interface RecognitionCardProps {
  readonly card: Recognition
  readonly review: ReviewHandle
  readonly verdictRef: Ref<HTMLElement>
  readonly lessonNumberOf: LessonNumberOf
}

export function RecognitionCard({
  card,
  review,
  verdictRef,
  lessonNumberOf,
}: RecognitionCardProps): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const prompt = fixedCopy((catalog) => catalog.reviewRecognitionPrompt())
  const glossLanguage = prompt.language
  const submit = (event: FormEvent): void => {
    event.preventDefault()
    review.check()
  }
  return (
    <>
      <ReviewBlock cue={card.word} cueLang="en" frame={frameTextOf(card.frame)} review={review} />
      <form onSubmit={submit} className="flex flex-col gap-4">
        <fieldset
          disabled={review.answered !== undefined}
          className="m-0 flex flex-col gap-2 border-0 p-0"
        >
          <legend className="mb-2 font-sans text-caption text-ink-muted">
            <LabelText label={prompt} />
          </legend>
          {card.choices.map((choice) => (
            <label
              key={choice.choiceId}
              lang={glossLanguage}
              className="flex min-h-secondary cursor-pointer items-center gap-3 rounded-md border border-line-strong bg-surface px-3 py-2 font-sans text-gloss text-ink has-checked:border-action has-checked:font-bold"
            >
              <input
                type="radio"
                name={card.wordId}
                value={choice.choiceId}
                checked={review.choice?.choiceId === choice.choiceId}
                onChange={() => review.choose(choice)}
                className="size-icon accent-action"
              />
              {choice.gloss}
            </label>
          ))}
        </fieldset>
        {review.answered === undefined && (
          <CheckAction
            isWaiting={review.isWaiting}
            blockedReason={
              review.choice === undefined
                ? fixedCopy((catalog) => catalog.reviewCheckNoChoice())
                : undefined
            }
          />
        )}
        {review.answered !== undefined && (
          <RatedVerdictLines
            answered={review.answered}
            answerLang={glossLanguage}
            rightAnswer={review.answered.verdict.gloss}
            verdictRef={verdictRef}
            onNext={review.next}
            lessonNumberOf={lessonNumberOf}
          />
        )}
      </form>
    </>
  )
}

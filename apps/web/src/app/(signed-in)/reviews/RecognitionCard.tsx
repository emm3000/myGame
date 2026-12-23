import { type FormEvent, type ReactElement, useState } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { FormAlert } from '@/design-system/FormAlert'
import { LabelText } from '@/design-system/LabelText'
import type { CardProps } from './CardProps'
import { CheckButton } from './CheckButton'
import { ReviewBlock } from './ReviewBlock'
import { ReviewVerdict } from './ReviewVerdict'
import { useAnswer } from './useAnswer'

export function RecognitionCard({
  review,
  dueCount,
  walk,
  lessons,
}: CardProps<'recognition'>): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const [choice, setChoice] = useState<(typeof review.choices)[number]>()
  const answer = useAnswer(review.wordId, walk)
  const { verdict } = answer
  const prompt = fixedCopy((catalog) => catalog.reviewRecognitionPrompt())
  const chooseFirst = fixedCopy((catalog) => catalog.reviewCheckNoChoice())

  const submit = (event: FormEvent): void => {
    event.preventDefault()
    if (choice !== undefined) {
      answer.check({ sent: choice.choiceId, shown: choice.gloss })
    }
  }

  return (
    <>
      <ReviewBlock
        cue={review.word}
        cueLanguage="en"
        frame={review.frame}
        dueCount={dueCount}
        walk={walk}
        isAnswered={verdict !== undefined}
      />
      <form onSubmit={submit} className="flex flex-col gap-4">
        <fieldset disabled={verdict !== undefined} className="m-0 flex flex-col gap-2 border-0 p-0">
          <legend className="mb-2 font-sans text-caption text-ink-muted">
            <LabelText label={prompt} />
          </legend>
          {review.choices.map((offered) => (
            <label
              key={offered.choiceId}
              lang={prompt.language}
              className="flex min-h-secondary cursor-pointer items-center gap-3 rounded-md border border-line-strong bg-surface px-3 py-2 font-sans text-gloss text-ink has-checked:border-action has-checked:font-bold"
            >
              <input
                type="radio"
                name={review.wordId}
                value={offered.choiceId}
                checked={choice?.choiceId === offered.choiceId}
                onChange={() => setChoice(offered)}
                className="size-icon accent-action"
              />
              {offered.gloss}
            </label>
          ))}
        </fieldset>
        {verdict === undefined ? (
          <CheckButton
            isChecking={answer.isSending}
            blockedBy={choice === undefined ? chooseFirst : undefined}
          />
        ) : (
          <ReviewVerdict
            verdict={verdict}
            answer={answer}
            rightAnswer={verdict.gloss}
            answerLanguage={prompt.language}
            lessons={lessons}
            walk={walk}
          />
        )}
      </form>
      {answer.hasFailed && (
        <FormAlert message={fixedCopy((catalog) => catalog.refusalUnexpected())} />
      )}
    </>
  )
}

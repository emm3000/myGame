import { ReviewAnswerRequestSchema } from '@mygame/contracts'
import { type FormEvent, type ReactElement, useState } from 'react'
import { usePlayerCopy } from '@/copy/usePlayerCopy'
import { FormAlert } from '@/design-system/FormAlert'
import { LabelText } from '@/design-system/LabelText'
import { TextField } from '@/design-system/TextField'
import type { CardProps } from './CardProps'
import { RecallActions } from './RecallActions'
import { ReviewBlock } from './ReviewBlock'
import { ReviewVerdict } from './ReviewVerdict'
import { useAnswer } from './useAnswer'
import { useHint } from './useHint'

const longestAnswer = ReviewAnswerRequestSchema.shape.answer.maxLength ?? undefined

export function RecallCard({ review, dueCount, walk, lessons }: CardProps<'recall'>): ReactElement {
  const { fixedCopy } = usePlayerCopy()
  const [typed, setTyped] = useState('')
  const answer = useAnswer(review.wordId, walk)
  const hint = useHint(review.wordId, walk)
  const [lastSent, setLastSent] = useState<'answer' | 'hint'>()
  const hasLastSentFailed = lastSent === 'hint' ? hint.hasFailed : answer.hasFailed
  const { verdict } = answer
  const prompt = fixedCopy((catalog) => catalog.reviewRecallPrompt())

  const submit = (event: FormEvent): void => {
    event.preventDefault()
    if (typed !== '') {
      setLastSent('answer')
      answer.check({ sent: typed, shown: typed })
    }
  }

  const askHint = (): void => {
    setLastSent('hint')
    hint.ask()
  }

  return (
    <>
      <ReviewBlock
        cue={review.gloss}
        cueLanguage={prompt.language}
        frame={review.gappedFrame}
        dueCount={dueCount}
        walk={walk}
        isAnswered={verdict !== undefined}
      />
      <form onSubmit={submit} className="flex flex-col gap-4">
        <p className="m-0 font-sans text-caption text-ink-muted">
          <LabelText label={prompt} />
        </p>
        <TextField
          label={fixedCopy((catalog) => catalog.reviewAnswerField())}
          name="answer"
          type="text"
          autoComplete="off"
          lang="en"
          value={typed}
          maxLength={longestAnswer}
          onChange={setTyped}
          isDisabled={verdict !== undefined}
        />
        {verdict === undefined ? (
          <RecallActions isEmpty={typed === ''} answer={answer} hint={hint} askHint={askHint} />
        ) : (
          <ReviewVerdict
            verdict={verdict}
            answer={answer}
            rightAnswer={verdict.word}
            answerLanguage="en"
            lessons={lessons}
            walk={walk}
          />
        )}
      </form>
      {hasLastSentFailed && (
        <FormAlert message={fixedCopy((catalog) => catalog.refusalUnexpected())} />
      )}
    </>
  )
}

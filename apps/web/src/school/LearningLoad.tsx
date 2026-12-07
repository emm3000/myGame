import type { ReactElement, Ref } from 'react'
import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import { usePlayerCopy } from '../copy/usePlayerCopy'
import { focusTargetClass } from '../design-system/focusTargetClass'
import type { Label } from '../design-system/Label'
import { LabelText } from '../design-system/LabelText'
import { Track } from '../design-system/Track'
import { joinFinishPieces } from '../time/joinFinishPieces'
import type { LiveTown } from '../town/liveTown'
import { capWaitPiecesOf } from './capWaitPiecesOf'
import { isPastLearningCap, type LessonCardContent } from './lessonCardOf'

export interface LearningLoadProps {
  readonly town: LiveTown
  readonly nextOpen: LessonCardContent | undefined
  readonly lineRef: Ref<HTMLParagraphElement>
}

const learningFullLineOf = (copy: PlayerCopy, count: number, town: LiveTown): Label =>
  chromeWithFiguresOf(copy, (catalog, figure) => {
    const pieces = capWaitPiecesOf(catalog, town)
    const wordCount = figure(String(count))
    return pieces === null
      ? catalog.schoolLearningFull({ count, wordCount })
      : catalog.schoolLearningFullNextWordDue({
          count,
          wordCount,
          timeLeft: joinFinishPieces(pieces.map(figure)),
        })
  })

export function LearningLoad({ town, nextOpen, lineRef }: LearningLoadProps): ReactElement {
  const copy = usePlayerCopy()
  const { inLearning, cap } = town.overview.learning
  return (
    <section className="flex flex-col gap-2 rounded-md bg-surface-raised p-5">
      <p
        ref={lineRef}
        tabIndex={-1}
        className={`m-0 rounded-sm font-sans text-body text-ink ${focusTargetClass}`}
      >
        <LabelText label={copy.chrome((catalog) => catalog.schoolLearning({ inLearning, cap }))} />
      </p>
      <Track value={inLearning} total={cap} fillClass="fill-action" />
      {nextOpen !== undefined && isPastLearningCap(nextOpen, town.overview) && (
        <p className="m-0 font-sans text-caption text-warning-ink">
          <LabelText label={learningFullLineOf(copy, nextOpen.enteringWordCount, town)} />
        </p>
      )}
    </section>
  )
}

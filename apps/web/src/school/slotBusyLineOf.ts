import { chromeWithFiguresOf } from '../copy/chromeWithFiguresOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { formatFinish } from '../time/formatFinish'
import { formatFinishPieces } from '../time/formatFinishPieces'
import { joinFinishPieces } from '../time/joinFinishPieces'
import { lessonNameOf } from '../town/lessonNameOf'
import type { LiveLesson, LiveTown } from '../town/liveTown'

export function slotBusyLineOf(
  { lessonId, remainingSeconds }: LiveLesson,
  { overview, at }: LiveTown,
  copy: PlayerCopy,
): Label {
  const name = lessonNameOf(lessonId, overview)
  if (name.kind === 'released') {
    return copy.fixedCopy((catalog, pieces) =>
      catalog.schoolReleasedSlotBusy({
        band: name.band,
        number: name.set,
        timeLeft: formatFinish(pieces, remainingSeconds, at),
      }),
    )
  }
  return chromeWithFiguresOf(copy, (catalog, figure) =>
    catalog.schoolLessonSlotBusy({
      number: name.number,
      timeLeft: joinFinishPieces(formatFinishPieces(catalog, remainingSeconds, at).map(figure)),
    }),
  )
}

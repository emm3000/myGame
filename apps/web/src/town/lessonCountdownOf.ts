import type { PlayerCopy } from '../copy/PlayerCopy'
import type { SlotCountdown } from '../design-system/CountdownLine'
import type { Label } from '../design-system/Label'
import { finishTimeOf } from './finishTimeOf'
import { type LessonName, lessonNameOf } from './lessonNameOf'
import type { LiveLesson, LiveTown } from './liveTown'

const readyWordsOf = (copy: PlayerCopy, name: LessonName): Label => {
  switch (name.kind) {
    case 'shelved':
      return copy.chrome((catalog) => catalog.townNextLessonReadyIn({ number: name.number }))
    case 'released':
      return copy.fixedCopy((catalog) =>
        catalog.townNextReleasedReadyIn({ band: name.band, number: name.set }),
      )
    default: {
      const unreachable: never = name
      return unreachable
    }
  }
}

export const lessonCountdownOf = (
  copy: PlayerCopy,
  { lessonId, remainingSeconds }: LiveLesson,
  { overview, at }: LiveTown,
): SlotCountdown => ({
  words: readyWordsOf(copy, lessonNameOf(lessonId, overview)),
  time: finishTimeOf(copy, remainingSeconds, at),
})

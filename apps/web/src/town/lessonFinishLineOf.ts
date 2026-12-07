import type { TownOverview } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { lessonNameOf } from './lessonNameOf'

export function lessonFinishLineOf(
  copy: PlayerCopy,
  overview: TownOverview,
  lessonId: string,
): Label {
  const name = lessonNameOf(lessonId, overview)
  switch (name.kind) {
    case 'shelved':
      return copy.chrome((catalog) => catalog.shellLessonFinishLine({ number: name.number }))
    case 'released':
      return copy.fixedCopy((catalog) =>
        catalog.shellLessonFinishReleased({ band: name.band, number: name.set }),
      )
  }
}

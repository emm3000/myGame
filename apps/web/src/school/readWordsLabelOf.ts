import type { TownOverview } from '@mygame/contracts'
import { chromeAroundOf } from '../copy/chromeAroundOf'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { lessonNameOf } from '../town/lessonNameOf'
import { lessonLinesOf } from './lessonLinesOf'

export function readWordsLabelOf(
  lessonId: string,
  overview: TownOverview,
  copy: PlayerCopy,
): Label {
  const name = lessonNameOf(lessonId, overview)
  if (name.kind === 'released') {
    return chromeAroundOf(
      copy,
      (catalog, title) => `${title} · ${catalog.schoolLessonReadWords()}`,
      lessonLinesOf(name, copy).title,
    )
  }
  return copy.chrome(
    (catalog) =>
      `${catalog.schoolLessonTitle({ number: name.number })} · ${catalog.schoolLessonReadWords()}`,
  )
}

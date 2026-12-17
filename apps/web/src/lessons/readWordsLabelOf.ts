import type { LearnerOverview } from '@mygame/contracts'
import type { PlayerCopy } from '../copy/PlayerCopy'
import type { Label } from '../design-system/Label'
import { lessonNumberOf } from '../learner/lessonNumberOf'

export function readWordsLabelOf(
  lessonId: string,
  overview: LearnerOverview,
  copy: PlayerCopy,
): Label {
  const number = lessonNumberOf(lessonId, overview)
  return copy.chrome(
    (catalog) => `${catalog.lessonsLessonTitle({ number })} · ${catalog.lessonsLessonReadWords()}`,
  )
}

import type { PlayerCopy } from '../copy/PlayerCopy'
import type { NextStepAction } from './NextStepAction'

export const readWordsActionOf = (copy: PlayerCopy, lessonId: string): NextStepAction => ({
  label: copy.chrome((catalog) => catalog.lessonsLessonReadWords()),
  to: '/learn/lessons/$lessonId',
  lessonId,
})

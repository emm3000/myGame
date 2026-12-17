import type { LessonWord } from '../../domain/Lesson'
import { anchorFrameOf } from './anchorFrameOf'
import type { FrameLearner } from './FrameLearner'
import type { KeepGoingSpans } from './KeepGoingSpan'
import { readWordSpansOf } from './readWordSpansOf'

export const readingFrameOf = (word: LessonWord, learner: FrameLearner): KeepGoingSpans =>
  readWordSpansOf(word, anchorFrameOf(word), learner, (wordId) => wordId === word.id)

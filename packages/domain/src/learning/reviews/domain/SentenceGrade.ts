import type { PlayerId } from '#player/PlayerId'
import type { WordId } from '../../domain/Lesson'

export type SentenceGrade = 'close' | 'missed'

export type GradeSentenceCommand = {
  readonly playerId: PlayerId
  readonly wordId: WordId
  readonly grade: SentenceGrade
}

import type { WordId } from '../../domain/Lesson'

export type CallPhrase = {
  readonly wordId: WordId
  readonly phrase: string
  readonly meaning: string
}

export type CallOffer = readonly [CallPhrase, CallPhrase, CallPhrase]

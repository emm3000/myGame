import type { OwnSentenceFault } from '../../feedback/domain/OwnSentenceFault'

export type ReplyFault = OwnSentenceFault | 'outOfTurn'

import type { DomainError } from '#DomainError'
import type { HeldCard } from '#learning/domain/HeldCard'
import type { PlayerId } from '#player/PlayerId'
import type { Result } from '#Result'
import type { Instant } from '#time/Instant'
import type { TipKind } from '../guidance/domain/TipKind'
import type { Town } from './Town'

export type TownWithSchool = {
  readonly town: Town
  readonly cards: ReadonlyArray<HeldCard>
  readonly seenAt: Instant | undefined
  readonly seenTips: ReadonlyArray<TipKind>
}

export interface TownReader {
  townWithSchoolOf(playerId: PlayerId): Promise<Result<TownWithSchool | undefined, DomainError>>
}

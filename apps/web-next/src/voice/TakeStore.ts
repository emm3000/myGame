export type KeepAnswer = 'kept' | 'deleted' | 'unreachable'

export interface TakeSlot {
  readonly keep: (take: Blob) => Promise<KeepAnswer>
}

export interface TakeStore {
  readonly read: (frame: string) => Promise<Blob | undefined>
  readonly openSlot: (frame: string) => Promise<TakeSlot>
  readonly deleteAll: () => Promise<void>
}

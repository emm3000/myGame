export interface TakeStore {
  readonly read: (frame: string) => Promise<Blob | undefined>
  readonly keep: (frame: string, take: Blob) => Promise<void>
  readonly deleteAll: () => Promise<void>
}

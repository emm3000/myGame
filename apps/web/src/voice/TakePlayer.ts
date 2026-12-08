export interface TakePlayer {
  readonly play: (take: Blob) => void
  readonly stop: () => void
}

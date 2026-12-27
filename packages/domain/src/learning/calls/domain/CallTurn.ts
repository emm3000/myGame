export type CallExchange = {
  readonly reply: string
  readonly line: string
}

export type CallTurn = {
  readonly storyId: string
  readonly phrases: ReadonlyArray<string>
  readonly unsaid: ReadonlyArray<string>
  readonly exchanges: ReadonlyArray<CallExchange>
  readonly reply: string
  readonly isLast: boolean
}

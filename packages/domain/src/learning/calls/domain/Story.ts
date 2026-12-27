import type { WordId } from '../../domain/Lesson'

export type StoryUnit = {
  readonly wordId: WordId
  readonly forms: readonly [string, ...ReadonlyArray<string>]
  readonly allowsWordsBetween: boolean
}

export type Story = {
  readonly id: string
  readonly firstLine: string
  readonly units: ReadonlyArray<StoryUnit>
}

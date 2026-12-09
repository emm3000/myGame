import type { KeepGoingWord } from '@mygame/contracts'
import type { ReactElement } from 'react'
import { VoicedSentences } from '../voice/VoicedSentences'

export interface WordFramesProps {
  readonly words: ReadonlyArray<KeepGoingWord>
}

export function WordFrames({ words }: WordFramesProps): ReactElement {
  return <VoicedSentences sentences={words.flatMap(({ frames }) => frames)} />
}

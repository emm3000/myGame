import type { LearnerOverview } from '@mygame/contracts'

type WordReading = NonNullable<LearnerOverview['lessons'][number]['words'][number]['reading']>

export const wordReadingOf = (word: string, sentence: string): WordReading => {
  const [before = '', after = ''] = sentence.split(word)
  return {
    word,
    frame: [
      { text: before, support: null, isReadWord: false },
      { text: word, support: null, isReadWord: true },
      { text: after, support: null, isReadWord: false },
    ],
  }
}

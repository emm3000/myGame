import type { FrameWorksheetRow } from './FrameWorksheetRow'
import { frameGap } from './frameGap'
import type { LessonContentFiles, LexiconEntry } from './readLessonContentFiles'

type Frame = LexiconEntry['frames'][number]

type WorksheetLessons = Pick<LessonContentFiles, 'lessons'>

const filledGap = (gappedFrame: string, lemma: string): string => {
  const [opening = '', ...rest] = gappedFrame.split(frameGap)
  const words = lemma.split(' ')
  return rest.reduce((filled, after, index) => {
    const isLastGap = index === rest.length - 1
    const filler = isLastGap ? words.slice(index).join(' ') : words[index]
    return `${filled}${filler === undefined || filler === '' ? frameGap : filler}${after}`
  }, opening)
}

const otherLessonWordsOf = (
  entry: LexiconEntry,
  { lessons }: WorksheetLessons,
): ReadonlyArray<LexiconEntry> =>
  (lessons.find(({ content }) => content.wordIds.includes(entry.id))?.words ?? []).filter(
    ({ id }) => id !== entry.id,
  )

export const frameWorksheetRowOf = (
  entry: LexiconEntry,
  frame: Frame,
  content: WorksheetLessons,
): FrameWorksheetRow => ({
  wordId: entry.id,
  word: entry.lemma,
  frame: frame.frame,
  glossEs: entry.gloss.es ?? null,
  definition: entry.definition ?? null,
  anchorFrame: entry.frames[0].frame,
  filledGaps: otherLessonWordsOf(entry, content).map(({ lemma }) =>
    filledGap(frame.gappedFrame, lemma),
  ),
})

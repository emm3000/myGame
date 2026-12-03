import type { LexiconContent } from '@mygame/contracts'
import type { FrameWorksheetRow } from './FrameWorksheetRow'
import { frameGap } from './frameGap'
import type { LessonContentFiles, LexiconEntry } from './readLessonContentFiles'

type Frame = LexiconEntry['frames'][number]

type WorksheetContent = Pick<LessonContentFiles, 'lessons' | 'lexicon'>

const isSameFrame = (one: Frame, other: Frame): boolean =>
  one.frame === other.frame && one.gappedFrame === other.gappedFrame

const isNewFrame = (entry: LexiconEntry, frame: Frame, base: LexiconContent): boolean =>
  !(base.find(({ id }) => id === entry.id)?.frames ?? []).some((known) => isSameFrame(known, frame))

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
  { lessons }: WorksheetContent,
): ReadonlyArray<LexiconEntry> =>
  (lessons.find(({ content }) => content.wordIds.includes(entry.id))?.words ?? []).filter(
    ({ id }) => id !== entry.id,
  )

const rowOf = (
  entry: LexiconEntry,
  frame: Frame,
  content: WorksheetContent,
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

export const frameWorksheetRowsOf = (
  content: WorksheetContent,
  base: LexiconContent,
): ReadonlyArray<FrameWorksheetRow> =>
  content.lexicon.flatMap((entry) =>
    entry.frames
      .filter((frame) => isNewFrame(entry, frame, base))
      .map((frame) => rowOf(entry, frame, content)),
  )

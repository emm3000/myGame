import type { LexiconContent } from '@mygame/contracts'
import type { FrameWorksheetRow } from './FrameWorksheetRow'
import { frameWorksheetRowOf } from './frameWorksheetRowOf'
import type { LessonContentFiles, LexiconEntry } from './readLessonContentFiles'

type Frame = LexiconEntry['frames'][number]

type WorksheetContent = Pick<LessonContentFiles, 'lessons' | 'lexicon'>

const isSameFrame = (one: Frame, other: Frame): boolean =>
  one.frame === other.frame && one.gappedFrame === other.gappedFrame

const isNewFrame = (entry: LexiconEntry, frame: Frame, base: LexiconContent): boolean =>
  !(base.find(({ id }) => id === entry.id)?.frames ?? []).some((known) => isSameFrame(known, frame))

export const frameWorksheetRowsOf = (
  content: WorksheetContent,
  base: LexiconContent,
): ReadonlyArray<FrameWorksheetRow> =>
  content.lexicon.flatMap((entry) =>
    entry.frames
      .filter((frame) => isNewFrame(entry, frame, base))
      .map((frame) => frameWorksheetRowOf(entry, frame, content)),
  )

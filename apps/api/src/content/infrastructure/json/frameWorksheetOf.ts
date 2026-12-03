import type { LexiconContent } from '@mygame/contracts'
import type { FrameWorksheetRow } from './FrameWorksheetRow'
import { frameWorksheetRowsOf } from './frameWorksheetRowsOf'
import type { LessonContentFiles } from './readLessonContentFiles'

const header = [
  '| Word | Frame | Gloss (es) | Definition | Anchor frame | Other lesson words in the gap | Mark |',
  '|---|---|---|---|---|---|---|',
]

const markdownRowOf = (row: FrameWorksheetRow): string =>
  `| ${[
    row.word,
    row.frame,
    row.glossEs ?? '',
    row.definition ?? '',
    row.anchorFrame,
    row.filledGaps.join('<br>'),
    '',
  ].join(' | ')} |`

export const frameWorksheetOf = (
  content: Pick<LessonContentFiles, 'lessons' | 'lexicon'>,
  base: LexiconContent,
): string => [...header, ...frameWorksheetRowsOf(content, base).map(markdownRowOf)].join('\n')

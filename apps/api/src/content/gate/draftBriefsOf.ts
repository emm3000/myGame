import { MAXIMUM_FRAMES } from '@mygame/contracts'
import type { Draft } from '../infrastructure/json/Draft'
import type { DraftBrief } from '../infrastructure/json/DraftBrief'
import { isUnitLesson } from '../infrastructure/json/isUnitLesson'
import type {
  LessonContentFiles,
  LessonOfFiles,
  LexiconEntry,
} from '../infrastructure/json/readLessonContentFiles'
import type { PendingFile } from '../infrastructure/json/readPendingFile'
import { cardWordPositionsOf } from './cardWordPositionsOf'
import { framePlacementsOf } from './framePlacementsOf'
import { frameWordAdmissionsOf } from './frameWordAdmissionsOf'

type BriefContent = Pick<LessonContentFiles, 'curriculum' | 'grammar' | 'lessons' | 'lexicon'>

type BriefRequest = {
  readonly count: number
  readonly pending: ReadonlyArray<PendingFile>
}

type TargetLesson = {
  readonly lessonId: string
  readonly position: number
}

type BriefTerms = {
  readonly admittedAt: ReadonlyMap<string, number>
  readonly taughtAt: ReadonlyMap<string, number>
}

const wordsAt = (
  positions: ReadonlyMap<string, number>,
  isAdmitted: (position: number) => boolean,
): string[] => [...positions].flatMap(([word, position]) => (isAdmitted(position) ? [word] : []))

const briefOf = (entry: LexiconEntry, target: TargetLesson, terms: BriefTerms): DraftBrief => ({
  wordId: entry.id,
  lemma: entry.lemma,
  partOfSpeech: entry.partOfSpeech,
  glossEs: entry.gloss.es ?? null,
  definition: entry.definition ?? null,
  frames: entry.frames.map(({ frame }) => frame),
  fromLessonId: target.lessonId,
  cardWords: wordsAt(terms.taughtAt, (taughtAt) => taughtAt < target.position),
  frameWords: wordsAt(
    terms.admittedAt,
    (admittedAt) => admittedAt > 0 && admittedAt <= target.position,
  ),
})

const lastFramePositionsOf = (content: BriefContent): ReadonlyMap<string, number> =>
  framePlacementsOf(content).frames.reduce(
    (positions, { entry, position }) =>
      new Map(positions).set(entry.id, Math.max(position, positions.get(entry.id) ?? 0)),
    new Map<string, number>(),
  )

const targetLessonOf = (
  lessons: ReadonlyArray<LessonOfFiles>,
  lastFramePosition: number,
): TargetLesson | undefined => {
  const index = lessons.findIndex(
    (lesson, lessonIndex) => lessonIndex + 1 > lastFramePosition && !isUnitLesson(lesson),
  )
  const lesson = lessons[index]
  return lesson === undefined ? undefined : { lessonId: lesson.content.id, position: index + 1 }
}

const pendingFramesOf = (item: Draft | LexiconEntry): ReadonlyArray<string> =>
  'frames' in item ? item.frames.map(({ frame }) => frame) : [item.frame]

const wordIdOf = (item: Draft | LexiconEntry): string => ('frames' in item ? item.id : item.wordId)

const pendingWordIdsOf = (
  lexicon: BriefContent['lexicon'],
  pending: ReadonlyArray<PendingFile>,
): ReadonlySet<string> => {
  const mergedFrames = new Map(
    lexicon.map(({ id, frames }) => [id, new Set(frames.map(({ frame }) => frame))] as const),
  )
  return new Set(
    pending
      .flat()
      .filter((item) =>
        pendingFramesOf(item).some((frame) => !mergedFrames.get(wordIdOf(item))?.has(frame)),
      )
      .map(wordIdOf),
  )
}

export const draftBriefsOf = (
  content: BriefContent,
  { count, pending }: BriefRequest,
): ReadonlyArray<DraftBrief> => {
  const terms = {
    admittedAt: frameWordAdmissionsOf(content),
    taughtAt: cardWordPositionsOf(content),
  }
  const lastFramePositions = lastFramePositionsOf(content)
  const pendingWordIds = pendingWordIdsOf(content.lexicon, pending)
  return content.lessons
    .flatMap(({ words }) => words)
    .filter(({ id, frames }) => frames.length < MAXIMUM_FRAMES && !pendingWordIds.has(id))
    .flatMap((entry) => {
      const target = targetLessonOf(content.lessons, lastFramePositions.get(entry.id) ?? 0)
      return target === undefined ? [] : [briefOf(entry, target, terms)]
    })
    .slice(0, count)
}

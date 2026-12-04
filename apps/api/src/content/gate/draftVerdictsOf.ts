import { LexiconContentSchema } from '@mygame/contracts'
import type { Draft } from '../infrastructure/json/Draft'
import type { DraftVerdict } from '../infrastructure/json/DraftVerdict'
import { frameWorksheetRowOf } from '../infrastructure/json/frameWorksheetRowOf'
import type { LexiconEntry } from '../infrastructure/json/readLessonContentFiles'
import { contentGateFailuresOf } from './checks/contentGateFailuresOf'
import type { GateContent } from './GateContent'
import { gappedFrameOf } from './gappedFrameOf'

type LaterFrame = LexiconEntry['frames'][number] & { readonly fromLessonId: string }

const laterFrameOf = (entry: LexiconEntry, { frame, fromLessonId }: Draft): LaterFrame => ({
  frame,
  gappedFrame: gappedFrameOf(entry.lemma, frame),
  fromLessonId,
})

const withEntry = (content: GateContent, drafted: LexiconEntry): GateContent => {
  const swapped = (entry: LexiconEntry): LexiconEntry => (entry.id === drafted.id ? drafted : entry)
  return {
    ...content,
    lexicon: content.lexicon.map(swapped),
    lessons: content.lessons.map((lesson) => ({ ...lesson, words: lesson.words.map(swapped) })),
  }
}

const schemaFailuresOf = (drafted: LexiconEntry): ReadonlyArray<string> =>
  (LexiconContentSchema.element.safeParse(drafted).error?.issues ?? []).map(
    ({ message }) => `${drafted.id}: ${message}`,
  )

const verdictOf = (
  content: GateContent,
  givenFailures: ReadonlySet<string>,
  draft: Draft,
): DraftVerdict => {
  const entry = content.lexicon.find(({ id }) => id === draft.wordId)
  if (entry === undefined) {
    return { draft, failures: [`${draft.wordId}: draft names a word the lexicon does not hold`] }
  }
  const later = laterFrameOf(entry, draft)
  const drafted: LexiconEntry = { ...entry, frames: [...entry.frames, later] }
  const failures = [
    ...schemaFailuresOf(drafted),
    ...contentGateFailuresOf(withEntry(content, drafted)).filter(
      (failure) => !givenFailures.has(failure),
    ),
  ]
  return failures.length > 0
    ? { draft, failures }
    : { draft, row: frameWorksheetRowOf(drafted, later, content) }
}

export const draftVerdictsOf = (
  content: GateContent,
  drafts: ReadonlyArray<Draft>,
): ReadonlyArray<DraftVerdict> => {
  const givenFailures = new Set(contentGateFailuresOf(content))
  return drafts.map((draft) => verdictOf(content, givenFailures, draft))
}

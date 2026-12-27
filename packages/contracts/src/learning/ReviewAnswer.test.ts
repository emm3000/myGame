import { describe, expect, it } from 'vitest'
import { ReviewAnswerSchema, ReviewVerdictSchema } from '../index'

const verdictSchema = ReviewVerdictSchema

const correct = {
  kind: 'correct',
  word: 'school',
  gloss: 'escuela',
  dueAt: '2026-11-23T09:10:00.000Z',
  stableWordCount: 10,
  retainedWordCount: 5,
  retainedLesson: null,
}

const wrong = {
  kind: 'wrong',
  word: 'home',
  gloss: 'hogar',
  dueAt: '2026-11-12T09:20:00.000Z',
  stableWordCount: 9,
  retainedWordCount: 0,
}

const comparison = {
  kind: 'comparison',
  word: 'home',
  frame: [
    { text: 'When', isMissed: false },
    { text: ' ', isMissed: false },
    { text: 'do', isMissed: true },
  ],
  typed: [{ text: 'When', isExtra: false }],
}

const lessonOneRetained = { lessonId: 'lesson-1', words: ['home', 'school'] }

describe('ReviewAnswerSchema', () => {
  it('parses a near-miss that names no correct form', () => {
    expect(verdictSchema.parse({ kind: 'nearMiss' })).toEqual({ kind: 'nearMiss' })
  })

  it('rejects a near-miss that gives the word away', () => {
    expect(verdictSchema.safeParse({ kind: 'nearMiss', word: 'school' }).success).toBe(false)
  })

  it('parses a correct answer with the next due instant', () => {
    expect(verdictSchema.parse(correct)).toEqual(correct)
  })

  it('parses a correct answer with the whole frame of its sentence', () => {
    const sameSentence = { ...correct, frame: "We're at school." }

    expect(verdictSchema.safeParse(sameSentence)).toEqual({ success: true, data: sameSentence })
  })

  it('rejects a correct answer whose frame is null, since a recall leaves the key out', () => {
    expect(verdictSchema.safeParse({ ...correct, frame: null }).success).toBe(false)
  })

  it('parses a wrong answer with the whole frame of its sentence', () => {
    const missedRecall = { ...wrong, frame: "We're at home." }

    expect(verdictSchema.safeParse(missedRecall)).toEqual({ success: true, data: missedRecall })
  })

  it.each([correct, wrong])('rejects a $kind answer whose frame is empty', (verdict) => {
    expect(verdictSchema.safeParse({ ...verdict, frame: '' }).success).toBe(false)
  })

  it('parses the lesson a correct answer retained with the words the learner holds', () => {
    const retaining = { ...correct, retainedLesson: lessonOneRetained }

    expect(verdictSchema.parse(retaining)).toEqual(retaining)
  })

  it('rejects a correct answer that does not say whether it retained a lesson', () => {
    const { retainedLesson: _, ...withoutRetainedLesson } = correct

    expect(verdictSchema.safeParse(withoutRetainedLesson).success).toBe(false)
  })

  it('rejects a retained lesson with a blank word', () => {
    const retainedLesson = { ...lessonOneRetained, words: [''] }

    expect(verdictSchema.safeParse({ ...correct, retainedLesson }).success).toBe(false)
  })

  it('rejects a verdict without the stable words after the answer', () => {
    const { stableWordCount: _, ...withoutCount } = correct

    expect(verdictSchema.safeParse(withoutCount).success).toBe(false)
  })

  it('rejects a verdict without the retained words after the answer', () => {
    const { retainedWordCount: _, ...withoutCount } = correct

    expect(verdictSchema.safeParse(withoutCount).success).toBe(false)
  })

  it('parses a comparison of the frame and the typed sentence', () => {
    expect(verdictSchema.safeParse(comparison)).toEqual({ success: true, data: comparison })
  })

  it('rejects a comparison that names a due instant, since it rates nothing', () => {
    expect(verdictSchema.safeParse({ ...comparison, dueAt: correct.dueAt }).success).toBe(false)
  })

  it('parses a close sentence with what a wrong answer carries', () => {
    const close = { ...wrong, kind: 'close' }

    expect(verdictSchema.safeParse(close)).toEqual({ success: true, data: close })
  })

  it('rejects a close sentence that names a retained lesson', () => {
    expect(verdictSchema.safeParse({ ...wrong, kind: 'close', retainedLesson: null }).success).toBe(
      false,
    )
  })

  it('parses a wrong answer with the correct form', () => {
    expect(verdictSchema.parse(wrong)).toEqual(wrong)
  })

  it('refuses a verdict that names a skill or an opened level', () => {
    expect(
      verdictSchema.safeParse({ ...correct, earnedSkill: null, openedLevel: null }).success,
    ).toBe(false)
    expect(verdictSchema.safeParse({ ...wrong, openedLevel: null }).success).toBe(false)
  })

  it('rejects a wrong answer that names a retained lesson', () => {
    expect(verdictSchema.safeParse({ ...wrong, retainedLesson: null }).success).toBe(false)
  })

  it('parses an answer that carries the verdict alone', () => {
    expect(ReviewAnswerSchema.parse({ verdict: { kind: 'nearMiss' } })).toEqual({
      verdict: { kind: 'nearMiss' },
    })
  })

  it('rejects an answer carrying a field it does not define', () => {
    expect(ReviewAnswerSchema.safeParse({ verdict: { kind: 'nearMiss' }, town: {} }).success).toBe(
      false,
    )
  })
})

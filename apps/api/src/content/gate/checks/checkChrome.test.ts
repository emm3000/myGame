import { describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import { contentOf, entryOf, lessonOneLexicon } from '../contentGate.testSupport'
import { readGateContent } from '../readGateContent'
import { checkChrome } from './checkChrome'

const shippedContent = apiPackagePath('content/')

const withEnglish = (englishMessages: Readonly<Record<string, string>>) =>
  contentOf({ englishMessages })

describe("content gate check 9, the chrome's words", () => {
  it('passes the shipped English chrome', () => {
    expect(checkChrome(readGateContent(shippedContent))).toEqual([])
  })

  it('passes a chrome message of frame words and the inflected words a chrome lesson teaches', () => {
    expect(checkChrome(withEnglish({ 'lessons.homes': 'We have homes for you.' }))).toEqual([])
  })

  it('fails a chrome message holding a card word no chrome lesson teaches', () => {
    expect(checkChrome(withEnglish({ 'lessons.leave': 'Leave home' }))).toEqual([
      'lessons.leave: holds leave, a card word no chrome lesson teaches',
    ])
  })

  it('fails a card word no chrome lesson teaches inside a plural or a select branch', () => {
    const message =
      '{count, plural, =1 {# home} other {# new homes}} {kind, select, food {food} other {left}}'

    expect(checkChrome(withEnglish({ 'lessons.count': message }))).toEqual([
      'lessons.count: holds new, a card word no chrome lesson teaches',
      'lessons.count: holds left, a card word no chrome lesson teaches',
    ])
  })

  it('fails a word the NGSL teaching list does not know', () => {
    expect(checkChrome(withEnglish({ 'lessons.upgrade': 'Upgrade home' }))).toEqual([
      'lessons.upgrade: holds upgrade, a card word no chrome lesson teaches',
    ])
  })

  it('exempts fixed copy', () => {
    const fixedCopy = {
      'auth.password': 'Password',
      'passwordReset.request.title': 'Leave home',
      'verification.banner.line': 'Leave home',
      'refusal.TokenInvalid': 'Leave home',
      'review.recallPrompt': 'Leave home',
      'mail.reset.subject': 'Leave home',
      'shell.signOut': 'Leave',
      'android.account.forgot_password_email': 'Leave home',
    }

    expect(checkChrome(withEnglish(fixedCopy))).toEqual([])
  })

  it('exempts an Android refusal as fixed copy', () => {
    expect(
      checkChrome(withEnglish({ 'android.lessons.lessons_refusal_unexpected': 'Leave home' })),
    ).toEqual([])
  })

  it('reads the count of reviews due as chrome', () => {
    expect(checkChrome(withEnglish({ 'review.dueCount': 'Leave home' }))).toEqual([
      'review.dueCount: holds leave, a card word no chrome lesson teaches',
    ])
  })

  it('fails a word only a lesson after the chrome lessons teaches', () => {
    const leave = entryOf('word-1', 'leave', 'We leave home.', { partOfSpeech: 'verb' })
    const content = contentOf({
      lexicon: [...lessonOneLexicon, leave],
      lessons: [
        ['lesson-1', lessonOneLexicon.map(({ id }) => id)],
        ['lesson-2', ['word-1']],
      ],
      chromeLessonCount: 1,
      englishMessages: { 'lessons.leave': 'Leave home' },
    })

    expect(checkChrome(content)).toEqual([
      'lessons.leave: holds leave, a card word no chrome lesson teaches',
    ])
  })

  it('exempts numbers, the unit symbols h, min, s and %, Townword and a placeholder', () => {
    const message =
      'Townword: {email}, 12 homes, 3 h 20 min 5 s, 40 %, {count, plural, other {# food}}'

    expect(checkChrome(withEnglish({ 'lessons.header': message }))).toEqual([])
  })
})

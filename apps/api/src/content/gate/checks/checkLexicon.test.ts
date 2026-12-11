import { describe, expect, it } from 'vitest'
import { apiPackagePath } from '#apiPackagePath.testSupport'
import {
  contentOf,
  entryOf,
  lessonOneFrameWords,
  lessonOneLexicon,
  structureOf,
} from '../contentGate.testSupport'
import { readGateContent } from '../readGateContent'
import { checkLexicon } from './checkLexicon'

const shippedContent = apiPackagePath('content/')

const lessonOneIds = lessonOneLexicon.map(({ id }) => id)

const lessonOneStructure = structureOf('lesson-1', lessonOneFrameWords)

describe('content gate check 1, the lexicon holds', () => {
  it('passes the shipped content', () => {
    expect(checkLexicon(readGateContent(shippedContent))).toEqual([])
  })

  it('fails a word id used twice', () => {
    const secondHome = entryOf('lesson-1-1', 'new', 'This is new.')

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, secondHome] }))).toEqual([
      'word id lesson-1-1 is used more than once',
    ])
  })

  it('fails a lemma that is neither an NGSL headword nor marked off-list', () => {
    const password = entryOf('word-1', 'password', 'This is my password.')

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, password] }))).toEqual([
      'word-1: password is neither an NGSL headword nor marked off-list',
    ])
  })

  it('passes a lemma outside the NGSL marked off-list that names work', () => {
    const password = entryOf('word-1', 'password', 'This is my password.', {
      isOffList: true,
      source: 'work',
    })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, password] }))).toEqual([])
  })

  it('fails an off-list word that does not name work', () => {
    const password = entryOf('word-1', 'password', 'This is my password.', { isOffList: true })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, password] }))).toEqual([
      'word-1: password is off-list but does not name work',
    ])
  })

  it('passes an NGSL headword that names work, taken ahead of its band', () => {
    const workNew = entryOf('word-1', 'new', 'This is new.', { source: 'work' })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workNew] }))).toEqual([])
  })

  it('passes the inflected forms of an off-list word', () => {
    const deploy = entryOf('word-1', 'deploy', 'We deploy it.', {
      partOfSpeech: 'verb',
      isOffList: true,
      source: 'work',
      inflectedForms: ['deploys', 'deployed', 'deploying'],
    })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, deploy] }))).toEqual([])
  })

  it('fails inflected forms on an entry that is not off-list', () => {
    const workNew = entryOf('word-1', 'new', 'This is new.', {
      source: 'work',
      inflectedForms: ['newer'],
    })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workNew] }))).toEqual([
      'word-1: new lists inflected forms but is not off-list',
    ])
  })

  it('fails an NGSL headword marked off-list', () => {
    const offListNew = entryOf('word-1', 'new', 'This is new.', { isOffList: true })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, offListNew] }))).toEqual([
      'word-1: new is an NGSL headword marked off-list',
    ])
  })

  it('passes a multi-word unit of NGSL and frame words that names its list', () => {
    const workOn = entryOf('unit-1', 'work on', 'We work on it.', { source: 'phave' })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workOn] }))).toEqual([])
  })

  it('fails a multi-word unit that names no list', () => {
    const workOn = entryOf('unit-1', 'work on', 'We work on it.')

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workOn] }))).toEqual([
      'unit-1: work on is a multi-word unit that names no list',
    ])
  })

  it('passes a multi-word unit that names work', () => {
    const workOn = entryOf('unit-1', 'work on', 'We work on it.', { source: 'work' })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workOn] }))).toEqual([])
  })

  it('fails a single word that names a unit list', () => {
    const listedNew = (source: 'phave' | 'phrase') =>
      entryOf('word-1', 'new', 'This is new.', { source })

    expect(
      (['phave', 'phrase'] as const).map((source) =>
        checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, listedNew(source)] })),
      ),
    ).toEqual([
      ['word-1: new is a single word that names a unit list'],
      ['word-1: new is a single word that names a unit list'],
    ])
  })

  it('fails a multi-word unit holding a word that is neither an NGSL headword nor a frame word', () => {
    const workOut = entryOf('unit-1', 'work out', 'We work out.', { source: 'phave' })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workOut] }))).toEqual([
      'unit-1: work out holds out, which is neither an NGSL headword nor a frame word',
    ])
  })

  it('fails a multi-word unit marked off-list', () => {
    const workOn = entryOf('unit-1', 'work on', 'We work on it.', {
      source: 'phave',
      isOffList: true,
    })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, workOn] }))).toEqual([
      'unit-1: work on is a multi-word unit marked off-list',
    ])
  })

  it('fails a card word taught by two lessons', () => {
    const lessons = [
      ['lesson-1', lessonOneIds],
      ['lesson-2', ['lesson-1-5']],
    ] as const

    expect(checkLexicon(contentOf({ lessons }))).toEqual([
      'lesson-1-5: food is taught by lesson-1 and lesson-2',
    ])
  })

  it('fails a lexicon entry that is a frame word', () => {
    const have = entryOf('word-1', 'have', 'We have it.', { partOfSpeech: 'verb' })

    expect(checkLexicon(contentOf({ lexicon: [...lessonOneLexicon, have] }))).toEqual([
      'word-1: have is a frame word, which never has a lexicon entry',
    ])
  })

  it('fails a frame word listed twice in the grammar', () => {
    const structures = [lessonOneStructure, structureOf('lesson-1', ['for'])]

    expect(checkLexicon(contentOf({ structures }))).toEqual([
      'frame word for is listed more than once',
    ])
  })

  it('fails a frame word outside the first 100 NGSL ranks', () => {
    const structures = [lessonOneStructure, structureOf('lesson-1', ['money'])]
    const lexicon = lessonOneLexicon.filter(({ lemma }) => lemma !== 'money')
    const lessons = [['lesson-1', lexicon.map(({ id }) => id)]] as const

    expect(checkLexicon(contentOf({ structures, lexicon, lessons }))).toEqual([
      'frame word money is not among the first 100 NGSL ranks',
    ])
  })
})

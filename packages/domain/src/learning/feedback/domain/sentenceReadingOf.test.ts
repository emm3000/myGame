import { describe, expect, it } from 'vitest'
import { sentenceReadingOf } from './sentenceReadingOf'

describe('sentenceReadingOf', () => {
  it('reads a sentence in lower case as its words and its marks', () => {
    expect(sentenceReadingOf('I study English on Monday.')).toEqual([
      'i',
      'study',
      'english',
      'on',
      'monday',
      '.',
    ])
  })

  it('reads a sentence the same whatever its capitals and the spaces around its marks', () => {
    expect(sentenceReadingOf('i study english on monday .')).toEqual(
      sentenceReadingOf('I study English on Monday.'),
    )
  })

  it('reads a sentence that ends in no mark as another sentence', () => {
    expect(sentenceReadingOf('I study English on Monday')).toEqual([
      'i',
      'study',
      'english',
      'on',
      'monday',
    ])
  })

  it('reads each mark as a token of its own', () => {
    expect(sentenceReadingOf('Hello , how are you ?')).toEqual([
      'hello',
      ',',
      'how',
      'are',
      'you',
      '?',
    ])
  })

  it('reads a mark with no space after it as the same mark', () => {
    expect(sentenceReadingOf('Hello,how are you?')).toEqual(
      sentenceReadingOf('Hello , how are you ?'),
    )
  })

  it('splits a word at an apostrophe', () => {
    expect(sentenceReadingOf("I don't know.")).toEqual(['i', 'don', "'", 't', 'know', '.'])
  })

  it('reads a typographic apostrophe as a straight one', () => {
    expect(sentenceReadingOf('I don’t know.')).toEqual(sentenceReadingOf("I don't know."))
  })

  it('reads typographic double quotes as straight ones', () => {
    expect(sentenceReadingOf('She said “no”.')).toEqual(['she', 'said', '"', 'no', '"', '.'])
  })

  it('reads an accented letter as a letter of its word', () => {
    expect(sentenceReadingOf('I like café.')).toEqual(['i', 'like', 'café', '.'])
  })

  it('reads a line break as a space', () => {
    expect(sentenceReadingOf('I like\ncoffee.')).toEqual(['i', 'like', 'coffee', '.'])
  })

  it('splits a word at a hyphen and keeps the mark', () => {
    expect(sentenceReadingOf("It's a well-known fact!")).toEqual([
      'it',
      "'",
      's',
      'a',
      'well',
      '-',
      'known',
      'fact',
      '!',
    ])
  })
})

import { existsSync, readdirSync, readFileSync } from 'node:fs'
import { basename, dirname } from 'node:path'
import { describe, expect, it } from 'vitest'
import { artProblemsOf } from './artProblemsOf'
import { placeSourcesOf, wordDrawablesOf } from './wordDrawablesOf'

const drawables = wordDrawablesOf()

const contentsOf = (name: string): string =>
  drawables.find((drawable) => basename(drawable.path) === name)?.contents ?? ''

const pathCountOf = (name: string): number => [...contentsOf(name).matchAll(/<path/g)].length

describe('the word drawables', () => {
  for (const { sourcePath, svg } of placeSourcesOf()) {
    it(`keeps ${basename(sourcePath)} to the art bible's rules`, () => {
      expect(artProblemsOf(svg)).toEqual([])
    })
  }

  for (const drawable of drawables) {
    it(`keeps ${basename(drawable.path)} as converted from ${basename(drawable.sourcePath)}`, () => {
      expect(existsSync(drawable.path) ? readFileSync(drawable.path, 'utf8') : 'missing').toBe(
        drawable.contents,
      )
    })
  }

  it('writes one word silhouette per place', () => {
    expect(drawables.length).toBe(7)
  })

  it('trims a word silhouette to its shapes', () => {
    expect(contentsOf('designsystem_word_homes.xml')).toContain(
      'android:viewportWidth="84"\n    android:viewportHeight="66"',
    )
  })

  it('moves a word silhouette to the corner of its trimmed viewport', () => {
    expect(contentsOf('designsystem_word_homes.xml')).toContain(
      '<group android:translateX="-8" android:translateY="-74">',
    )
  })

  it('keeps a word silhouette at the scale of the place card', () => {
    expect(contentsOf('designsystem_word_homes.xml')).toContain('android:height="74.366dp"')
  })

  it('draws no window on a word silhouette', () => {
    expect(pathCountOf('designsystem_word_storage.xml')).toBe(1)
  })

  it('names a two-word place in snake case', () => {
    expect(
      drawables.some(
        (drawable) => basename(drawable.path) === 'designsystem_word_power_station.xml',
      ),
    ).toBe(true)
  })

  it('keeps no place or word drawable without its svg source', () => {
    const directory = dirname(drawables[0]?.path ?? '')
    const converted = drawables.map((drawable) => basename(drawable.path)).sort()
    const committed = readdirSync(directory)
      .filter((fileName) => /^designsystem_(place|word)_/.test(fileName))
      .sort()

    expect(committed).toEqual(converted)
  })
})

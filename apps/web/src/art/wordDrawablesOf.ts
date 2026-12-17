import { readdirSync, readFileSync } from 'node:fs'
import { basename, join } from 'node:path'
import type { PlaceSource, WordDrawable } from './WordDrawable'
import { wordDrawableOf } from './wordDrawableOf'

const placeArtDirectory = join(import.meta.dirname, '../../public/art/places')
const drawableDirectory = join(
  import.meta.dirname,
  '../../../android/core/designsystem/src/main/res/drawable',
)

function resourceNameOf(fileName: string): string {
  const snake = fileName
    .replace(/\.svg$/, '')
    .replace(/[A-Z]/g, (capital) => `_${capital.toLowerCase()}`)
    .replaceAll('-', '_')
  return `designsystem_word_${snake}`
}

export function placeSourcesOf(): ReadonlyArray<PlaceSource> {
  return readdirSync(placeArtDirectory)
    .filter((fileName) => fileName.endsWith('.svg'))
    .sort()
    .map((fileName) => {
      const sourcePath = join(placeArtDirectory, fileName)
      return { sourcePath, svg: readFileSync(sourcePath, 'utf8') }
    })
}

export function wordDrawablesOf(): ReadonlyArray<WordDrawable> {
  return placeSourcesOf().map((source) => ({
    ...source,
    path: join(drawableDirectory, `${resourceNameOf(basename(source.sourcePath))}.xml`),
    contents: wordDrawableOf(source.svg),
  }))
}

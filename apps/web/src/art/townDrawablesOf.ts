import { readdirSync, readFileSync } from 'node:fs'
import { basename, join } from 'node:path'
import { placeAtLevelOf } from './placeAtLevelOf'
import { windowCount } from './placeShapesOf'
import type { TownArt, TownDrawable } from './TownDrawable'
import { vectorDrawableOf } from './vectorDrawableOf'
import { wordDrawableOf } from './wordDrawableOf'

const placeArtDirectory = join(import.meta.dirname, '../../public/art/places')
const drawableDirectory = join(
  import.meta.dirname,
  '../../../android/core/designsystem/src/main/res/drawable',
)

type DrawableCut = { readonly prefix: string; readonly suffix: string; readonly contents: string }

const levels = Array.from({ length: windowCount + 1 }, (_, level) => level)

const cutsOf = (svg: string): ReadonlyArray<DrawableCut> => [
  ...levels.map((level) => ({
    prefix: 'designsystem_place_',
    suffix: `_${level}`,
    contents: vectorDrawableOf(placeAtLevelOf(svg, level)),
  })),
  {
    prefix: 'designsystem_word_',
    suffix: '',
    contents: wordDrawableOf(placeAtLevelOf(svg, 0)),
  },
]

function resourceNameOf(prefix: string, fileName: string): string {
  const snake = fileName
    .replace(/\.svg$/, '')
    .replace(/[A-Z]/g, (capital) => `_${capital.toLowerCase()}`)
    .replaceAll('-', '_')
  return `${prefix}${snake}`
}

export function townArtOf(): ReadonlyArray<TownArt> {
  return readdirSync(placeArtDirectory)
    .filter((fileName) => fileName.endsWith('.svg'))
    .sort()
    .map((fileName) => {
      const sourcePath = join(placeArtDirectory, fileName)
      return { sourcePath, svg: readFileSync(sourcePath, 'utf8') }
    })
}

export function townDrawablesOf(): ReadonlyArray<TownDrawable> {
  return townArtOf().flatMap((art) =>
    cutsOf(art.svg).map(({ prefix, suffix, contents }) => ({
      ...art,
      path: join(
        drawableDirectory,
        `${resourceNameOf(prefix, basename(art.sourcePath))}${suffix}.xml`,
      ),
      contents,
    })),
  )
}

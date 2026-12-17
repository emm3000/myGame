import type { ArtTag } from '../art/ArtTag'
import { placeSilhouetteOf } from '../design-system/placeSilhouetteOf'

type DrawnPlace = 'homes' | 'farm' | 'factory' | 'powerStation' | 'storage' | 'school' | 'office'

const placesByWord: ReadonlyMap<string, DrawnPlace> = new Map([
  ['home', 'homes'],
  ['farm', 'farm'],
  ['factory', 'factory'],
  ['station', 'powerStation'],
  ['storage', 'storage'],
  ['school', 'school'],
  ['office', 'office'],
])

export function wordArtOf(word: string): ReadonlyArray<ArtTag> | undefined {
  const place = placesByWord.get(word)
  return place === undefined ? undefined : placeSilhouetteOf(place, 'on-block')
}

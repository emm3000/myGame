import type { ArtTag } from './ArtTag'
import { pathDataOf } from './pathDataOf'

export function vectorPathOf(tag: ArtTag): string {
  return [
    '    <path',
    `        android:fillColor="${tag.attributes.fill ?? ''}"`,
    `        android:pathData="${pathDataOf(tag)}" />`,
  ].join('\n')
}

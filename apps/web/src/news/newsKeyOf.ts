import type { TownNewsItem } from '@mygame/contracts'

export function newsKeyOf(item: TownNewsItem): string {
  const params = 'params' in item ? JSON.stringify(item.params) : ''
  return `${item.kind}:${item.occurredAt}:${params}`
}

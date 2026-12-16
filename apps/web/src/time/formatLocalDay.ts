import type { TimeCatalog } from '../copy/PlayerCopy'

export function formatLocalDay(catalog: TimeCatalog, instant: Date): string {
  const month = new Intl.DateTimeFormat(catalog.locale, { month: 'short' }).format(instant)
  return `${instant.getDate()} ${month}`
}

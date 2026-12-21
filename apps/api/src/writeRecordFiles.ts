import { mkdirSync, readdirSync, rmSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import type { RecordedSitting } from './recordSittings'

export const writeRecordFiles = (
  folder: string,
  records: Readonly<Record<string, ReadonlyArray<RecordedSitting>>>,
): void => {
  mkdirSync(folder, { recursive: true })
  const printed = readdirSync(folder, { withFileTypes: true }).filter(
    (entry) => entry.isFile() && entry.name.endsWith('.json'),
  )
  for (const { name } of printed) {
    rmSync(join(folder, name))
  }
  for (const [route, sittings] of Object.entries(records)) {
    writeFileSync(join(folder, `${route}.json`), `${JSON.stringify(sittings, null, 2)}\n`)
  }
}

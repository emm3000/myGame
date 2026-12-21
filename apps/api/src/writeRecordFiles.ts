import { mkdirSync, readdirSync, rmSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { type DeclaredOperations, missingStatusesOf } from './missingStatusesOf'
import type { RecordedSitting } from './recordSittings'

export const writeRecordFiles = (
  folder: string,
  records: Readonly<Record<string, ReadonlyArray<RecordedSitting>>>,
  document: DeclaredOperations,
): void => {
  const missing = missingStatusesOf(records, document)
  if (missing.length > 0) {
    throw new Error(`the record lacks ${missing.join(', ')}`)
  }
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

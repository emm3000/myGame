import { execFileSync } from 'node:child_process'
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { Client } from 'pg'
import { backendSittings } from '#backendSittings/backendSittings'
import { migratePostgres } from '#platform/infrastructure/persistence/migratePostgres'
import {
  recreateDatabase,
  siblingDatabaseUrl,
} from '#platform/infrastructure/persistence/recreateDatabase'
import { dumpSchema } from './dumpSchema'
import { firstDifferingLineOf } from './firstDifferingLineOf'
import { type RecordedSitting, recordSittings } from './recordSittings'
import { writeRecordFiles } from './writeRecordFiles'

const withClient = async (
  databaseUrl: string,
  work: (client: Client) => Promise<unknown>,
): Promise<void> => {
  const client = new Client({ connectionString: databaseUrl })
  await client.connect()
  try {
    await work(client)
  } finally {
    await client.end()
  }
}

const backendResources = fileURLToPath(
  new URL('../../backend/app/src/test/resources/', import.meta.url),
)

const writeBackendFile = (path: string, text: string): void => {
  const file = join(backendResources, path)
  mkdirSync(dirname(file), { recursive: true })
  writeFileSync(file, text)
}

const databaseUrl = process.env.DATABASE_URL
if (!databaseUrl || !['localhost', '127.0.0.1'].includes(new URL(databaseUrl).hostname)) {
  throw new Error('DATABASE_URL must name a Postgres on localhost')
}
const migratedUrl = siblingDatabaseUrl(databaseUrl, 'migrated')
const baselineUrl = siblingDatabaseUrl(databaseUrl, 'baseline')
await withClient(databaseUrl, async (maintenance) => {
  await recreateDatabase(maintenance, migratedUrl)
  await recreateDatabase(maintenance, baselineUrl)
})

await migratePostgres(migratedUrl)
const baseline = dumpSchema(migratedUrl)
await withClient(baselineUrl, (client) => client.query(baseline))
const rebuilt = dumpSchema(baselineUrl)
if (rebuilt !== baseline) {
  throw new Error(
    `V1 does not build the schema of Drizzle's migrations: ${firstDifferingLineOf(baseline, rebuilt)}`,
  )
}

const records: Record<string, ReadonlyArray<RecordedSitting>> = {}
for (const [route, sittings] of Object.entries(backendSittings)) {
  records[route] = await recordSittings(migratedUrl, sittings)
}
const printedAt = execFileSync('git', ['merge-base', 'origin/trunk', 'HEAD'], { encoding: 'utf8' })
writeBackendFile('db/migration/V1__baseline.sql', baseline)
writeRecordFiles(join(backendResources, 'hono'), records)
writeBackendFile('printed-at.txt', printedAt)

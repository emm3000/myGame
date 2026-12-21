import { execFileSync } from 'node:child_process'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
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
import { fsrsCasesText } from './fsrsCasesText.testSupport'
import { DeclaredOperationsSchema } from './missingStatusesOf'
import { recordContent } from './recordContent'
import { type RecordedSitting, recordSittings } from './recordSittings'
import { replaceFolder } from './replaceFolder'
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

const shippedContent = fileURLToPath(new URL('../content/', import.meta.url))
const shippedResources = fileURLToPath(
  new URL('../../backend/app/src/main/resources/', import.meta.url),
)
const testResources = fileURLToPath(
  new URL('../../backend/app/src/test/resources/', import.meta.url),
)
const sharedTestResources = fileURLToPath(
  new URL('../../backend/core/src/testFixtures/resources/', import.meta.url),
)

const writeBackendFile = (file: string, text: string): void => {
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
const openApiDocument = DeclaredOperationsSchema.parse(
  JSON.parse(readFileSync(new URL('../openapi.json', import.meta.url), 'utf8')),
)
writeRecordFiles(join(testResources, 'hono'), records, openApiDocument)
writeBackendFile(join(testResources, 'db/migration/V1__baseline.sql'), baseline)
replaceFolder(join(shippedContent, 'lessons'), join(shippedResources, 'lessons'))
replaceFolder(join(recordContent, 'lessons'), join(testResources, 'record-lessons'))
writeBackendFile(join(sharedTestResources, 'fsrs-cases.json'), fsrsCasesText())
writeBackendFile(join(testResources, 'printed-at.txt'), printedAt)
